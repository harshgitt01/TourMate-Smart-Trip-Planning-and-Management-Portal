package com.travel.booking.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/** Once a minute, settles bookings whose payment window has passed. */
@Component
public class UnpaidBookingJob {

    private static final Logger log = LoggerFactory.getLogger(UnpaidBookingJob.class);

    private final BookingService service;
    private final long holdMinutes;

    public UnpaidBookingJob(BookingService service, @Value("${app.bookings.hold-minutes:30}") long holdMinutes) {
        this.service = service;
        this.holdMinutes = holdMinutes;
    }

    @Scheduled(initialDelay = 60_000, fixedDelay = 60_000)
    public void settle() {
        for (Long id : service.unpaidSince(LocalDateTime.now().minusMinutes(holdMinutes))) {
            try {
                service.settleUnpaid(id);
            } catch (RuntimeException e) {
                log.warn("Booking {} could not be settled. It will be retried.", id, e);
            }
        }
    }
}
