package com.example.backend.service;

import com.example.backend.dto.review.ReviewRequest;
import com.example.backend.dto.review.ReviewResponse;
import com.example.backend.dto.review.StationReviewsResponse;
import com.example.backend.entity.Review;
import com.example.backend.entity.Station;
import com.example.backend.entity.Status;
import com.example.backend.entity.User;
import com.example.backend.exception.ForbiddenOperationException;
import com.example.backend.repository.ReservationRepository;
import com.example.backend.repository.ReviewRepository;
import com.example.backend.repository.StationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final StationRepository stationRepository;
    private final ReservationRepository reservationRepository;

    public ReviewService(ReviewRepository reviewRepository,
                         StationRepository stationRepository,
                         ReservationRepository reservationRepository) {
        this.reviewRepository = reviewRepository;
        this.stationRepository = stationRepository;
        this.reservationRepository = reservationRepository;
    }

    @Transactional(readOnly = true)
    public StationReviewsResponse getStationReviews(Long stationId, User user) {
        Station station = findStation(stationId);
        List<Review> reviews = reviewRepository.findByStationOrderByCreatedAtDesc(station);

        Double average = reviews.isEmpty()
                ? null
                : Math.round(reviews.stream().mapToInt(Review::getRating).average().orElse(0) * 10) / 10.0;

        List<ReviewResponse> responses = reviews.stream().map(review -> toResponse(review, user)).toList();
        ReviewResponse myReview = responses.stream().filter(ReviewResponse::mine).findFirst().orElse(null);
        boolean canReview = user != null && myReview == null && isEligible(user, station);
        boolean ownStation = user != null && isStationOperator(user, station);

        return new StationReviewsResponse(average, reviews.size(), canReview, ownStation, myReview, responses);
    }

    @Transactional
    public ReviewResponse create(User user, Long stationId, ReviewRequest request) {
        Station station = findStation(stationId);

        if (isStationOperator(user, station)) {
            throw new ForbiddenOperationException("Kendi istasyonunuzu değerlendiremezsiniz.");
        }
        if (!hasCompletedCharge(user, station)) {
            throw new IllegalStateException("Sadece şarjını tamamladığınız istasyonları değerlendirebilirsiniz.");
        }
        if (reviewRepository.findByUserAndStation(user, station).isPresent()) {
            throw new IllegalStateException("Bu istasyonu zaten değerlendirdiniz. Mevcut değerlendirmenizi düzenleyebilirsiniz.");
        }

        Review review = new Review();
        review.setUser(user);
        review.setStation(station);
        apply(review, request);
        reviewRepository.save(review);
        return toResponse(review, user);
    }

    @Transactional
    public ReviewResponse update(User user, Long reviewId, ReviewRequest request) {
        Review review = findOwnedReview(user, reviewId);
        apply(review, request);
        return toResponse(review, user);
    }

    @Transactional
    public void delete(User user, Long reviewId) {
        reviewRepository.delete(findOwnedReview(user, reviewId));
    }

    private void apply(Review review, ReviewRequest request) {
        review.setRating(request.rating());
        String comment = request.comment() == null ? null : request.comment().trim();
        review.setComment(comment == null || comment.isEmpty() ? null : comment);
    }

    private boolean isEligible(User user, Station station) {
        return !isStationOperator(user, station) && hasCompletedCharge(user, station);
    }

    private boolean hasCompletedCharge(User user, Station station) {
        return reservationRepository.existsByUserAndChargingUnits_StationAndStatus(user, station, Status.COMPLETED);
    }

    private boolean isStationOperator(User user, Station station) {
        return station.getOperator() != null && station.getOperator().getId() == user.getId();
    }

    private Station findStation(Long stationId) {
        return stationRepository.findById(stationId)
                .orElseThrow(() -> new IllegalArgumentException("İstasyon bulunamadı."));
    }

    private Review findOwnedReview(User user, Long reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new IllegalArgumentException("Değerlendirme bulunamadı."));
        if (review.getUser().getId() != user.getId()) {
            throw new ForbiddenOperationException("Bu değerlendirme size ait değil.");
        }
        return review;
    }

    private ReviewResponse toResponse(Review review, User currentUser) {
        User author = review.getUser();
        String surname = author.getSurname();
        String displayName = author.getName()
                + (surname != null && !surname.isBlank() ? " " + surname.charAt(0) + "." : "");
        boolean mine = currentUser != null && author.getId() == currentUser.getId();
        return new ReviewResponse(review.getId(), displayName, review.getRating(), review.getComment(),
                review.getCreatedAt(), mine);
    }
}
