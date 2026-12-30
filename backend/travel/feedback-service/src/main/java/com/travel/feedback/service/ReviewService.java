package com.travel.feedback.service;

import com.travel.common.AuthUser;
import com.travel.feedback.controller.ReviewController.ReviewRequest;
import com.travel.feedback.entity.Review;
import com.travel.feedback.repository.RatingSummary;
import com.travel.feedback.repository.ReviewRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviews;

    public ReviewService(ReviewRepository reviews) {
        this.reviews = reviews;
    }

    public Review create(AuthUser user, ReviewRequest request) {
        if (reviews.existsByUserIdAndPackageId(user.id(), request.packageId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You've already reviewed this trip. Delete that review to write a new one.");
        }
        Review r = new Review();
        r.setUserId(user.id());
        r.setAuthorName(user.name());
        r.setPackageId(request.packageId());
        r.setRating(request.rating());
        r.setComment(request.comment().trim());
        r.setReviewDate(LocalDateTime.now());
        return reviews.save(r);
    }

    public List<Review> all() {
        return reviews.findAllByOrderByIdDesc();
    }

    public List<Review> mine(AuthUser user) {
        return reviews.findByUserIdOrderByIdDesc(user.id());
    }

    public List<Review> forPackage(Long packageId) {
        return reviews.findByPackageIdOrderByIdDesc(packageId);
    }

    public List<RatingSummary> summary() {
        return reviews.summarise();
    }

    public void delete(AuthUser user, Long id) {
        Review r = reviews.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "That review doesn't exist."));
        if (!user.isAdmin() && !user.id().equals(r.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only delete your own reviews.");
        }
        reviews.delete(r);
    }
}
