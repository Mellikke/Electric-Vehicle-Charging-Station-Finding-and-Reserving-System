package com.example.backend.repository;

import com.example.backend.entity.ChargingUnits;
import com.example.backend.entity.Reservation;
import com.example.backend.entity.Station;
import com.example.backend.entity.Status;
import com.example.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    @Query("select r from Reservation r "
            + "join fetch r.user "
            + "join fetch r.chargingUnits u "
            + "join fetch u.station "
            + "join fetch u.connectorType "
            + "order by r.createdAt desc")
    List<Reservation> findAllDetailed();

    boolean existsByChargingUnitsAndStatusInAndStartTimeBeforeAndEndTimeAfter(
            ChargingUnits chargingUnits, Collection<Status> statuses, LocalDateTime end, LocalDateTime start);

    List<Reservation> findByChargingUnitsAndStatusInAndEndTimeAfterOrderByStartTimeAsc(
            ChargingUnits chargingUnits, Collection<Status> statuses, LocalDateTime time);

    List<Reservation> findByUserOrderByStartTimeDesc(User user);

    List<Reservation> findByChargingUnits_Station_OperatorOrderByStartTimeDesc(User operator);

    boolean existsByUserAndChargingUnits_StationAndStatus(User user, Station station, Status status);

    List<Reservation> findByStatusAndStartTimeBefore(Status status, LocalDateTime time);

    List<Reservation> findByStatusAndEndTimeBefore(Status status, LocalDateTime time);
}
