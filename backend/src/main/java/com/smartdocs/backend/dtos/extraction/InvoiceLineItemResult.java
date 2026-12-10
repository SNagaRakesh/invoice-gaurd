package com.smartdocs.backend.dtos.extraction;

import java.math.BigDecimal;

public record InvoiceLineItemResult(
        String description,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal amount
) {
}
