package com.travel.catalog.repository;

import com.travel.catalog.entity.TourPackage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TourPackageRepository extends JpaRepository<TourPackage, Long> {

    List<TourPackage> findByDestinationId(Long destinationId);

    /** One conditional update, so two people can't both take the last seat. Returns 0 if there aren't enough. */
    @Modifying(clearAutomatically = true)
    @Query("""
            update TourPackage p set p.availableSlots = p.availableSlots - :seats
            where p.id = :id and p.availableSlots >= :seats""")
    int reserve(@Param("id") Long id, @Param("seats") int seats);

    @Modifying(clearAutomatically = true)
    @Query("update TourPackage p set p.availableSlots = p.availableSlots + :seats where p.id = :id")
    int release(@Param("id") Long id, @Param("seats") int seats);
}
