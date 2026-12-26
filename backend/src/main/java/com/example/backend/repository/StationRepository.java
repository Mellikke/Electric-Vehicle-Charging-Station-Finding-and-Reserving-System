package com.example.backend.repository;

import com.example.backend.entity.Station;
import com.example.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StationRepository extends JpaRepository<Station, Long> {

    Optional<Station> findByOcmId(Long ocmId);

    boolean existsByOcmId(Long ocmId);

    List<Station> findByCityIgnoreCase(String city);

    List<Station> findByOperatorIsNullOrderByCityAscNameAsc();

    List<Station> findByOperator(User operator);
}