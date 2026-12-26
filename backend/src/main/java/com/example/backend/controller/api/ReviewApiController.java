package com.example.backend.controller.api;

import com.example.backend.dto.review.ReviewRequest;
import com.example.backend.dto.review.ReviewResponse;
import com.example.backend.dto.review.StationReviewsResponse;
import com.example.backend.entity.User;
import com.example.backend.service.ReviewService;
import com.example.backend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ReviewApiController {

    private final ReviewService reviewService;
    private final UserService userService;

    public ReviewApiController(ReviewService reviewService, UserService userService) {
        this.reviewService = reviewService;
        this.userService = userService;
    }

    @GetMapping("/stations/{stationId}/reviews")
    public StationReviewsResponse list(@AuthenticationPrincipal UserDetails principal, @PathVariable Long stationId) {
        User user = principal != null ? userService.getByEmail(principal.getUsername()) : null;
        return reviewService.getStationReviews(stationId, user);
    }

    @PostMapping("/stations/{stationId}/reviews")
    public ResponseEntity<ReviewResponse> create(@AuthenticationPrincipal UserDetails principal,
                                                 @PathVariable Long stationId,
                                                 @Valid @RequestBody ReviewRequest request) {
        ReviewResponse response = reviewService.create(currentUser(principal), stationId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/reviews/{id}")
    public ReviewResponse update(@AuthenticationPrincipal UserDetails principal,
                                 @PathVariable Long id,
                                 @Valid @RequestBody ReviewRequest request) {
        return reviewService.update(currentUser(principal), id, request);
    }

    @DeleteMapping("/reviews/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserDetails principal, @PathVariable Long id) {
        reviewService.delete(currentUser(principal), id);
        return ResponseEntity.noContent().build();
    }

    private User currentUser(UserDetails principal) {
        return userService.getByEmail(principal.getUsername());
    }
}
