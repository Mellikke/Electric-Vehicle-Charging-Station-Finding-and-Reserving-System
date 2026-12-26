package com.example.backend.dto.station;

import com.example.backend.entity.ChargingType;
import com.example.backend.entity.UnitStatus;

import java.math.BigDecimal;
import java.util.List;

public record UnitResponse(
        Long id,
        String connectorType,
        ChargingType chargingType,
        BigDecimal powerKw,
        BigDecimal pricePerKwh,
        UnitStatus status,
        boolean reservable,
        List<Integer> durationOptions,
        List<TimeRangeResponse> busySlots
) {
}
