package com.example.backend.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Ad boş bırakılamaz.") String name,
        @NotBlank(message = "Soyad boş bırakılamaz.") String surname,
        @NotBlank(message = "E-posta boş bırakılamaz.")
        @Email(message = "Geçerli bir e-posta adresi girin.") String email,
        @NotBlank(message = "Şifre boş bırakılamaz.")
        @Size(min = 6, message = "Şifre en az 6 karakter olmalıdır.") String password
) {
}
