package com.travel.booking.service;

import com.travel.booking.client.CatalogClient;
import com.travel.booking.client.CatalogClient.PackageInfo;
import com.travel.booking.controller.BookingController.BookingRequest;
import com.travel.booking.controller.PaymentController.Checkout;
import com.travel.booking.entity.Booking;
import com.travel.booking.entity.BookingStatus;
import com.travel.booking.entity.Payment;
import com.travel.booking.payment.PaymentGateway;
import com.travel.booking.repository.BookingRepository;
import com.travel.common.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * PENDING (seats held) becomes CONFIRMED once the provider reports payment,
 * CANCELLED if the traveller or an admin cancels, or EXPIRED if payment never arrives.
 */
@Service
public class BookingService {

    private final BookingRepository bookings;
    private final CatalogClient catalog;
    private final PaymentGateway payments;

    public BookingService(BookingRepository bookings, CatalogClient catalog, PaymentGateway payments) {
        this.bookings = bookings;
        this.catalog = catalog;
        this.payments = payments;
    }

    public Booking create(AuthUser user, BookingRequest request) {
        int seats = request.travellers();
        PackageInfo tour = catalog.reserve(request.packageId(), seats);
        try {
            Booking b = new Booking();
            b.setUserId(user.id());
            b.setTravellerName(user.name());
            b.setTravellerEmail(user.email());
            b.setPackageId(tour.id());
            b.setPackageName(tour.packageName());
            b.setDestinationName(tour.destination().name());
            b.setDuration(tour.duration());
            b.setTravelDate(request.travelDate());
            b.setTravellers(seats);
            b.setTotalAmount(tour.price().multiply(BigDecimal.valueOf(seats)));
            b.setBookingDate(LocalDateTime.now());
            b.setStatus(BookingStatus.PENDING);
            return bookings.save(b);
        } catch (RuntimeException e) {
            catalog.release(request.packageId(), seats);
            throw e;
        }
    }

    public List<Booking> mine(AuthUser user) {
        return bookings.findByUserIdOrderByIdDesc(user.id());
    }

    public List<Booking> all() {
        return bookings.findAllByOrderByIdDesc();
    }

    public Booking one(AuthUser user, Long id) {
        Booking b = bookings.findById(id).orElseThrow(BookingService::notFound);
        requireAccess(user, b);
        return b;
    }

    @Transactional
    public Checkout startPayment(AuthUser user, Long id) {
        Booking b = lock(user, id);
        requirePending(b);
        if (b.getPaymentIntentId() == null) {
            b.setPaymentIntentId(payments.create(b.getId(), b.getTotalAmount()));
        }
        return new Checkout(payments.mode(), payments.clientSecret(b.getPaymentIntentId()));
    }

    @Transactional
    public Booking confirmPayment(AuthUser user, Long id) {
        Booking b = lock(user, id);
        if (b.getStatus() == BookingStatus.CONFIRMED) {
            return b;
        }
        requirePending(b);
        if (b.getPaymentIntentId() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment hasn't been started for this booking.");
        }
        payments.browserReportedPaid(b.getPaymentIntentId());
        if (!payments.isPaid(b.getPaymentIntentId())) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED, "The payment hasn't gone through yet.");
        }
        markPaid(b);
        return b;
    }

    /** Cancelling a paid booking refunds it in full. Travellers can do this until the day before travel. */
    @Transactional
    public Booking cancel(AuthUser user, Long id) {
        Booking b = lock(user, id);
        if (b.getStatus() == BookingStatus.CANCELLED || b.getStatus() == BookingStatus.EXPIRED) {
            return b;
        }
        if (!user.isAdmin() && b.getTravelDate() != null && !b.getTravelDate().isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This trip has already started, so it can't be cancelled online.");
        }
        close(b, BookingStatus.CANCELLED);
        return b;
    }

    public List<Long> unpaidSince(LocalDateTime before) {
        return bookings.findIdsByStatusBefore(BookingStatus.PENDING, before);
    }

    /** Confirms the booking if it was paid but the browser closed too early, otherwise frees its seats. */
    @Transactional
    public void settleUnpaid(Long id) {
        Booking b = bookings.lockById(id).orElseThrow(BookingService::notFound);
        if (b.getStatus() != BookingStatus.PENDING) {
            return;
        }
        if (b.getPaymentIntentId() != null && payments.isPaid(b.getPaymentIntentId())) {
            markPaid(b);
        } else {
            close(b, BookingStatus.EXPIRED);
        }
    }

    private void markPaid(Booking b) {
        Payment p = new Payment();
        p.setBooking(b);
        p.setAmount(b.getTotalAmount());
        p.setPaymentMethod(payments.mode().toUpperCase());
        p.setSuccessful(true);
        p.setPaymentDate(LocalDateTime.now());
        b.setPayment(p);
        b.setStatus(BookingStatus.CONFIRMED);
    }

    private void close(Booking b, BookingStatus status) {
        if (b.getPaymentIntentId() != null) {
            payments.refundOrVoid(b.getPaymentIntentId());
            if (b.getPayment() != null) {
                b.getPayment().setRefundedAt(LocalDateTime.now());
            }
        }
        // Bookings from before seat tracking never took any seats.
        if (b.getTravellers() != null) {
            catalog.release(b.getPackageId(), b.getTravellers());
        }
        b.setStatus(status);
    }

    private Booking lock(AuthUser user, Long id) {
        Booking b = bookings.lockById(id).orElseThrow(BookingService::notFound);
        requireAccess(user, b);
        return b;
    }

    /** Someone else's booking looks the same as a missing one. */
    private static void requireAccess(AuthUser user, Booking b) {
        if (!user.isAdmin() && !user.id().equals(b.getUserId())) {
            throw notFound();
        }
    }

    private static void requirePending(Booking b) {
        if (b.getStatus() != BookingStatus.PENDING || b.getTotalAmount() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This booking can't be paid for any more. Make a new booking.");
        }
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "That booking doesn't exist.");
    }
}
