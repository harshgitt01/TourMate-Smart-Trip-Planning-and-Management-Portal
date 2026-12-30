package com.travel.feedback.repository;

import com.travel.feedback.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findAllByOrderByIdDesc();

    List<Review> findByPackageIdOrderByIdDesc(Long packageId);

    List<Review> findByUserIdOrderByIdDesc(Long userId);

    boolean existsByUserIdAndPackageId(Long userId, Long packageId);

    @Query("""
            select new com.travel.feedback.repository.RatingSummary(r.packageId, avg(r.rating), count(r))
            from Review r group by r.packageId""")
    List<RatingSummary> summarise();
}
