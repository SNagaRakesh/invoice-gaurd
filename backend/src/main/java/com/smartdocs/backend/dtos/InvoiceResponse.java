package com.smartdocs.backend.dtos;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record InvoiceResponse(
        Long id,

        String vendorName,

        Long invoiceNumber,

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
