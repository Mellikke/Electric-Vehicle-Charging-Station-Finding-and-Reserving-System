package com.example.backend.dto.reservation;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record CreateReservationRequest(
        @NotNull(message = "Şarj ünitesi seçilmelidir.") Long unitId,
        @NotNull(message = "Başlangıç saati seçilmelidir.") LocalDateTime startTime,
        @NotNull(message = "Süre seçilmelidir.") Integer durationMinutes
) {
}
