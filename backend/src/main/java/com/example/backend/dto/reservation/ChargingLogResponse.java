package com.example.backend.dto.reservation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ChargingLogResponse(
        Long id,
        String stationName,
        String city,
        String district,
        String connectorType,
        BigDecimal powerKw,
        LocalDateTime startTime,
        LocalDateTime endTime,
        BigDecimal energyKwh,
        BigDecimal unitPrice,
        BigDecimal totalCost
) {
}
