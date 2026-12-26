package com.example.backend.dto.station;

import com.example.backend.entity.ChargingType;

public record ConnectorTypeResponse(Long id, String title, ChargingType chargingType) {
}
