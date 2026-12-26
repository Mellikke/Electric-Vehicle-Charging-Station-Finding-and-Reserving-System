package com.example.backend.repository;

import com.example.backend.entity.ChargingUnits;
import com.example.backend.entity.Station;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChargingUnitsRepository extends JpaRepository<ChargingUnits, Long> {

    List<ChargingUnits> findByStation(Station station);

    @Query("select u from ChargingUnits u join fetch u.station join fetch u.connectorType")
    List<ChargingUnits> findAllWithStationAndConnectorType();

    @Query("select u from ChargingUnits u join fetch u.connectorType where u.station = :station")
    List<ChargingUnits> findByStationWithConnectorType(@Param("station") Station station);
}