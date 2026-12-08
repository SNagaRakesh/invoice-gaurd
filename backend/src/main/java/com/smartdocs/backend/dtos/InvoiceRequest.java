package com.smartdocs.backend.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record InvoiceRequest(
        @NotNull
        @Size(max = 255)
        String vendorName,

        @Size(max = 100)
        Long invoiceNumber,

        LocalDateTime invoiceDate,

        LocalDateTime dueDate,

        @DecimalMin("0.00")
        @Digits(integer = 13, fraction = 2)
        BigDecimal subtotal,

        @DecimalMin("0.00")
        @Digits(integer = 13, fraction = 2)
        BigDecimal taxAmount,

        @DecimalMin("0.00")
        @Digits(integer = 13, fraction = 2)
        BigDecimal totalAmount,

        @Size(max = 10)
        String currency,

        @Valid
        List<InvoiceLineItemRequest> lineItems
) {
}
