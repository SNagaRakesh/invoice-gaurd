package com.smartdocs.backend.dtos;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InvoiceResponse(
        String id,

        String vendorName,

        String invoiceNumber,

        LocalDateTime invoiceDate,

        LocalDateTime dueDate,

        BigDecimal subtotal,

        BigDecimal taxAmount,

        BigDecimal totalAmount,

        String currency,

        String extractionSource,

        String verificationStatus,

        String originalFileName,

        LocalDateTime createdAt
) {
}
