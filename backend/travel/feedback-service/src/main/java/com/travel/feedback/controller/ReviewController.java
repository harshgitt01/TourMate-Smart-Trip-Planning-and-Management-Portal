package com.travel.feedback.controller;

import com.travel.common.AuthUser;
import com.travel.feedback.entity.Review;
import com.travel.feedback.repository.RatingSummary;
import com.travel.feedback.service.ReviewService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    public record ReviewRequest(
            @NotNull(message = "Choose a trip to review.") Long packageId,
            @NotNull(message = "Choose a rating.")
            @Min(value = 1, message = "Rating must be from 1 to 5.")
            @Max(value = 5, message = "Rating must be from 1 to 5.") Integer rating,
            @NotBlank(message = "Write a few words about the trip.")
            @Size(max = 1000, message = "Keep the review under 1,000 characters.") String comment) {
    }

    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    @GetMapping
    public List<Review> all() {
        return service.all();
    }

    @GetMapping("/summary")
    public List<RatingSummary> summary() {
        return service.summary();
    }

    @GetMapping("/me")
    public List<Review> mine(@AuthenticationPrincipal AuthUser user) {
        return service.mine(user);
    }

    @GetMapping("/package/{packageId}")
    public List<Review> forPackage(@PathVariable Long packageId) {
        return service.forPackage(packageId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Review create(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody ReviewRequest request) {
        return service.create(user, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        service.delete(user, id);
    }
}
