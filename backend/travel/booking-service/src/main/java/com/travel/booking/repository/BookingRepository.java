package com.travel.booking.repository;

import com.travel.booking.entity.Booking;
import com.travel.booking.entity.BookingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserIdOrderByIdDesc(Long userId);

    List<Booking> findAllByOrderByIdDesc();

    /** Locks the row, so paying, cancelling and expiring the same booking can't overlap. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> lockById(@Param("id") Long id);

    @Query("select b.id from Booking b where b.status = :status and b.bookingDate < :before")
    List<Long> findIdsByStatusBefore(@Param("status") BookingStatus status, @Param("before") LocalDateTime before);
}
