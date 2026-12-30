package com.travel.booking.entity;

public enum BookingStatus {
    /** Seats are held, payment hasn't arrived. */
    PENDING,
    CONFIRMED,
    CANCELLED,
    /** Payment never arrived, so the seats were given back. */
    EXPIRED
}
