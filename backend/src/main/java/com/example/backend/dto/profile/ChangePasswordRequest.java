package com.example.backend.dto.profile;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank(message = "Mevcut şifrenizi girin.") String currentPassword,
        @NotBlank(message = "Yeni şifrenizi girin.")
        @Size(min = 6, message = "Yeni şifre en az 6 karakter olmalıdır.") String newPassword
) {
}
