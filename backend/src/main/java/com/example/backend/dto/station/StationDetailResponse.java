package com.example.backend.dto.station;

import java.util.List;

public record StationDetailResponse(
        Long id,
        String name,
        String address,
        String city,
        String district,
        Double latitude,
        Double longitude,
        boolean hasOperator,
        List<UnitResponse> units
) {
}
