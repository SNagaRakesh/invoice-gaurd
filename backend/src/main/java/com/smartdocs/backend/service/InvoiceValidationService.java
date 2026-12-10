package com.smartdocs.backend.service;

import com.smartdocs.backend.dtos.extraction.InvoiceExtractionResult;
import com.smartdocs.backend.dtos.extraction.InvoiceLineItemResult;
import com.smartdocs.backend.dtos.validation.InvoiceValidationError;
import com.smartdocs.backend.dtos.validation.InvoiceValidationResult;
import com.smartdocs.backend.enums.ValidationStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Locale;

@Service
public class InvoiceValidationService {
    public InvoiceValidationResult validate(
            InvoiceExtractionResult invoice
    ) {
        List<InvoiceValidationError> errors = new ArrayList<>();

        if (invoice == null) {
            addErrors(errors, "invoice", "NULL_INVOICE",
                    "Invoice extraction result cannot be null.");
            return new InvoiceValidationResult(
                    ValidationStatus.INVALID, null, List.copyOf(errors)
            );
        }

        // Normalize textual fields
        String vendorName = normalize(invoice.vendorName());
        String invoiceNumber = normalize(invoice.invoiceNumber());
        String currency = normalizeCurrency(invoice.currency());

        // validate mandatory fields
        if (vendorName == null) {
            addErrors(errors, "vendorName", "MISSING_VENDOR_NAME",
                    "Vendor name is required.");
        }

        if (invoice.totalAmount() == null) {
            addErrors(errors, "totalAmount", "MISSING_TOTAL_AMOUNT",
                    "Invoice total amount is required.");
        }

        //validate monetary values
        validateAmount("subtotal", invoice.subtotal(), errors);
        validateAmount("taxAmount", invoice.taxAmount(), errors);
        validateAmount("totalAmount", invoice.totalAmount(), errors);

        //validate currency
        if (currency == null) {
            addErrors(errors, "currency", "INVALID_CURRENCY",
                    "A valid ISO 4217 currency is required.");
        }

        //validate date range
        if (invoice.invoiceDate() != null &&
                invoice.dueDate() != null &&
                invoice.dueDate().isBefore(invoice.invoiceDate())) {
            addWarning(errors, "dueDate", "INVALID_DATE_RANGE",
                    "Due date precedes invoice date.");
        }

        //validate invoice total
        validateInvoiceTotal(invoice, errors);

        //validate and normalize line items
        List<InvoiceLineItemResult> normalizedLineItems =
                validateLineItems(invoice.lineItems(), errors);

        InvoiceExtractionResult normalizedInvoice = new InvoiceExtractionResult(
                vendorName,
                invoiceNumber,
                invoice.invoiceDate(),
                invoice.dueDate(),
                currency,
                invoice.subtotal(),
                invoice.taxAmount(),
                invoice.totalAmount(),
                normalizedLineItems
        );

        ValidationStatus status = determineStatus(errors);

        return new InvoiceValidationResult(
                status, normalizedInvoice, List.copyOf(errors)
        );
    }

    private ValidationStatus determineStatus(List<InvoiceValidationError> errors) {
        if (errors.stream().anyMatch(
                error -> error.severity() == InvoiceValidationError.Severity.ERROR
        )) {
            return ValidationStatus.INVALID;
        }

        if (!errors.isEmpty()) {
            return ValidationStatus.REQUIRES_REVIEW;
        }
        return ValidationStatus.VALID;
    }

    private void validateAmount(
            String field,
            BigDecimal amount,
            List<InvoiceValidationError> errors
    ) {
        if (amount != null && amount.compareTo(BigDecimal.ZERO) < 0) {
            addErrors(errors, field, "NEGATIVE_AMOUNT",
                    field + " cannot be negative.");
        }
    }

    private List<InvoiceLineItemResult> validateLineItems(
            List<InvoiceLineItemResult> invoiceLineItems,
            List<InvoiceValidationError> errors
    ) {
        if (invoiceLineItems == null || invoiceLineItems.isEmpty()) {
            addWarning(errors, "lineItems", "MISSING_LINE_ITEMS",
                    "No line items were extracted.");
            return List.of();
        }

        List<InvoiceLineItemResult> normalizedLineItems = new ArrayList<>();

        for (int i = 0; i < invoiceLineItems.size(); i++) {
            InvoiceLineItemResult item = invoiceLineItems.get(i);
            String prefix = "lineItems[" + i + "]";

            if (item == null) {
                addErrors(errors, prefix, "NULL_LINE_ITEM",
                        "Line item cannot be null.");
                continue;
            }

            String description = normalize(item.description());

            if (description == null) {
                addErrors(errors, prefix + ".description",
                        "MISSING_DESCRIPTION",
                        "Line item description is required.");
            }

            if (item.quantity() == null
                    ||  item.quantity().compareTo(BigDecimal.ZERO) <= 0) {
                addErrors(errors, prefix + ".quantity",
                        "INVALID_QUANTITY",
                        "Quantity must be greater than zero.");
            }

            if (item.unitPrice() == null || item.unitPrice().compareTo(BigDecimal.ZERO) < 0) {
                addErrors(errors, prefix + ".unitPrice", "INVALID_UNIT_PRICE",
                        "unitPrice must be zero or greater.");
            }

            if (item.amount() == null || item.amount().compareTo(BigDecimal.ZERO) < 0) {
                addErrors(errors, prefix + ".amount", "INVALID_LINE_AMOUNT",
                        "Line amount must be zero or greater.");
            }

            //check quantity multiplied by unit price
            if (item.quantity() != null
                    && item.unitPrice() != null
                    && item.amount() != null
                    && item.quantity().compareTo(BigDecimal.ZERO) > 0
                    && item.unitPrice().compareTo(BigDecimal.ZERO) >= 0
                    && item.amount().compareTo(BigDecimal.ZERO) >= 0){
                BigDecimal expectedAmount = item.quantity().multiply(item.unitPrice())
                        .setScale(2, RoundingMode.HALF_UP);

                if (expectedAmount.compareTo(item.amount()) != 0) {
                    addWarning(errors, prefix + ".amount",
                            "LINE_AMOUNT_MISMATCH",
                            "Quantity multiplied by unit price "
                            + "does not match the line amount.");
                }
            }

            normalizedLineItems.add(new InvoiceLineItemResult(
                    description, item.quantity(), item.unitPrice(), item.amount()
            ));
        }
        return List.copyOf(normalizedLineItems);
    }

    private String normalizeCurrency(String currency) {
        if (currency == null ||  currency.isBlank()) {
            return null;
        }

        String normalized = currency.trim().toUpperCase(Locale.ROOT);

        try {
            Currency.getInstance(normalized);
            return normalized;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private void validateInvoiceTotal(
            InvoiceExtractionResult invoice,
            List<InvoiceValidationError> errors
    ) {
        if (invoice.subtotal() == null
                || invoice.totalAmount() == null
                || invoice.taxAmount() == null) {
            return;
        }

        BigDecimal expectedTotal = invoice.subtotal().add(invoice.taxAmount())
                .setScale(2, RoundingMode.HALF_UP);

        if (expectedTotal.compareTo(invoice.totalAmount()) != 0) {
            addWarning(errors, "totalAmount", "TOTAL_MISMATCH",
                    "Subtotal plus tax does not match the invoice total. "
                            + "Check for discounts, shipping or other adjustments.");
        }
    }

    private String normalize(String value) {
        if(value == null || value.isBlank()) {
            return null;
        }

        return value.trim().replaceAll("\\s+", " ");
    }

    private void addErrors(
            List<InvoiceValidationError> errors,
            String field,
            String code,
            String message
    ) {
        errors.add(new InvoiceValidationError(
                field, code, message, InvoiceValidationError.Severity.ERROR
        ));
    }

    private void addWarning(
            List<InvoiceValidationError> errors,
            String field,
            String code,
            String message
    ) {
        errors.add(new InvoiceValidationError(
                field, code, message, InvoiceValidationError.Severity.WARNING
        ));
    }
}
