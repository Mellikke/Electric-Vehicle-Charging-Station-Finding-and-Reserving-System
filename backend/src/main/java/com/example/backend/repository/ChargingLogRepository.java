package com.example.backend.repository;

import com.example.backend.entity.ChargingLog;
import com.example.backend.entity.Reservation;
import com.example.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ChargingLogRepository extends JpaRepository<ChargingLog, Long> {

    List<ChargingLog> findByUserOrderByStartTimeDesc(User user);

    Optional<ChargingLog> findByReservation(Reservation reservation);

    @Query("select l from ChargingLog l "
            + "join fetch l.user "
            + "join fetch l.chargingUnit u "
            + "join fetch u.station "
            + "join fetch u.connectorType "
            + "order by l.startTime desc")
    List<ChargingLog> findAllDetailed();
}
