package com.example.backend.dto.operator;

import com.example.backend.entity.UnitStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record UpdateUnitRequest(
        @NotNull(message = "Fiyat girilmelidir.")
        @DecimalMin(value = "0.01", message = "Fiyat 0'dan büyük olmalıdır.")
        @DecimalMax(value = "100.00", message = "Fiyat en fazla 100 TL olabilir.") BigDecimal pricePerKwh,
        @NotNull(message = "Ünite durumu seçilmelidir.") UnitStatus status
) {
}
