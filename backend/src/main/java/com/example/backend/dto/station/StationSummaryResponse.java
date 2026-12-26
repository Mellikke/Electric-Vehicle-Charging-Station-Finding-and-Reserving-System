package com.example.backend.dto.station;

import java.math.BigDecimal;
import java.util.List;

public record StationSummaryResponse(
        Long id,
        String name,
        String address,
        String city,
        String district,
        Double latitude,
        Double longitude,
        boolean hasOperator,
        boolean reservable,
        int unitCount,
        List<String> connectorTypes,
        BigDecimal maxPowerKw
) {
}
