package com.smartdocs.backend.dtos;

import java.math.BigDecimal;

public record InvoiceLineItemResponse(
        Long id,

        String description,

        BigDecimal quantity,

        BigDecimal unitPrice,

        BigDecimal lineTotal
) {
}
