package com.example.backend.dto.reservation;

import com.example.backend.entity.ChargingType;
import com.example.backend.entity.Status;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReservationResponse(
        Long id,
        Long stationId,
        String stationName,
        String city,
        String district,
        Long unitId,
        String connectorType,
        ChargingType chargingType,
        BigDecimal powerKw,
        BigDecimal pricePerKwh,
        LocalDateTime startTime,
        LocalDateTime endTime,
        LocalDateTime checkedInAt,
        Status status,
        LocalDateTime createdAt,
        String userFullName,
        String userEmail,
        boolean canCancel,
        boolean canCheckIn,
        boolean canFinish,
        boolean canDecide,
        Long chargedMinutes,
        BigDecimal chargedEnergyKwh,
        BigDecimal chargedCost,
        boolean canReview,
        boolean reviewed
) {
}
