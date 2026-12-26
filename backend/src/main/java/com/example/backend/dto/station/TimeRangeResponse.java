package com.example.backend.dto.station;

import java.time.LocalDateTime;

public record TimeRangeResponse(LocalDateTime start, LocalDateTime end) {
}
