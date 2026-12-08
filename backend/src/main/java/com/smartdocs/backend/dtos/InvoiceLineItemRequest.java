package com.smartdocs.backend.dtos;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record InvoiceLineItemRequest(
        @NotBlank
        String description,

        @NotNull
        @Positive
        @Digits(integer = 12, fraction = 3)
        BigDecimal quantity,

        @NotNull
        @DecimalMin("0.00")
        @Digits(integer = 13, fraction = 2)
        BigDecimal unitPrice,

        @NotNull
        @DecimalMin("0.00")
        @Digits(integer = 13, fraction = 2)
        BigDecimal lineTotal
) {
}
