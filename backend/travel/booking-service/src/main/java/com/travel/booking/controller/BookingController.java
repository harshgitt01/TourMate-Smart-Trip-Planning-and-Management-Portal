package com.travel.booking.controller;

import com.travel.booking.entity.Booking;
import com.travel.booking.service.BookingService;
import com.travel.common.AuthUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    /** The user, price and status are set by the server, so none of them are accepted here. */
    public record BookingRequest(
            @NotNull(message = "Choose a package.") Long packageId,
            @NotNull(message = "Choose a travel date.")
            @Future(message = "Choose a travel date in the future.") LocalDate travelDate,
            @NotNull(message = "Enter the number of travellers.")
            @Min(value = 1, message = "Book for at least 1 traveller.")
            @Max(value = 10, message = "Book for up to 10 travellers at a time.") Integer travellers) {
    }

    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Booking create(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody BookingRequest request) {
        return service.create(user, request);
    }

    /** Admin only (see SecurityConfig). */
    @GetMapping
    public List<Booking> all() {
        return service.all();
    }

    @GetMapping("/me")
    public List<Booking> mine(@AuthenticationPrincipal AuthUser user) {
        return service.mine(user);
    }

    @GetMapping("/{id}")
    public Booking one(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return service.one(user, id);
    }

    @PutMapping("/{id}/cancel")
    public Booking cancel(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return service.cancel(user, id);
    }
}
