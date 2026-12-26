package com.example.backend.dto.review;

import java.util.List;

public record StationReviewsResponse(
        Double averageRating,
        int reviewCount,
        boolean canReview,
        boolean ownStation,
        ReviewResponse myReview,
        List<ReviewResponse> reviews
) {
}
