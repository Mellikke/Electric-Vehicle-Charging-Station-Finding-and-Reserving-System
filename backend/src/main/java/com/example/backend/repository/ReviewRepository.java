package com.example.backend.repository;

import com.example.backend.entity.Review;
import com.example.backend.entity.Station;
import com.example.backend.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    @EntityGraph(attributePaths = "user")
    List<Review> findByStationOrderByCreatedAtDesc(Station station);

    Optional<Review> findByUserAndStation(User user, Station station);
}
