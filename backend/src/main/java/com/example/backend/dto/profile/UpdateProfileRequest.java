package com.example.backend.dto.profile;

import jakarta.validation.constraints.NotBlank;

public record UpdateProfileRequest(
        @NotBlank(message = "Ad boş bırakılamaz.") String name,
        @NotBlank(message = "Soyad boş bırakılamaz.") String surname
) {
}
