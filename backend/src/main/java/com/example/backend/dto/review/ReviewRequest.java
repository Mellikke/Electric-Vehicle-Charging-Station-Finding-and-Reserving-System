package com.example.backend.dto.review;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewRequest(
        @NotNull(message = "Puan seçilmelidir.")
        @Min(value = 1, message = "Puan 1 ile 5 arasında olmalıdır.")
        @Max(value = 5, message = "Puan 1 ile 5 arasında olmalıdır.") Integer rating,
        @Size(max = 255, message = "Yorum en fazla 255 karakter olabilir.") String comment
) {
}
