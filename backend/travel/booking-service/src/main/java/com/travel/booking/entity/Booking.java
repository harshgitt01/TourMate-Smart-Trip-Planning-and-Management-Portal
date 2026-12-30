package com.travel.booking.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Package details are copied in at booking time, so later catalog edits don't change what was sold.
 * Those copied fields are empty on bookings made before they existed.
 */
@Getter
@Setter
@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private String travellerName;
    private String travellerEmail;

    private Long packageId;
    private String packageName;
    private String destinationName;
    private String duration;

    private LocalDate travelDate;
    private Integer travellers;
    private BigDecimal totalAmount;

    private LocalDateTime bookingDate;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private BookingStatus status;

    @JsonIgnore
    private String paymentIntentId;

    @JsonIgnore
    @OneToOne(mappedBy = "booking", cascade = CascadeType.ALL)
    private Payment payment;
}
