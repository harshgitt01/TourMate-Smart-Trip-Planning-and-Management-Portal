package com.travel.booking.controller;

import com.travel.booking.entity.Booking;
import com.travel.booking.service.BookingService;
import com.travel.common.AuthUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments/booking/{bookingId}")
public class PaymentController {

    public record Checkout(String mode, String clientSecret) {
    }

    private final BookingService service;

    public PaymentController(BookingService service) {
        this.service = service;
    }

    @PostMapping("/start")
    public Checkout start(@AuthenticationPrincipal AuthUser user, @PathVariable Long bookingId) {
        return service.startPayment(user, bookingId);
    }

    /** Checks with the payment provider before confirming the booking. */
    @PostMapping("/confirm")
    public Booking confirm(@AuthenticationPrincipal AuthUser user, @PathVariable Long bookingId) {
        return service.confirmPayment(user, bookingId);
    }
}
