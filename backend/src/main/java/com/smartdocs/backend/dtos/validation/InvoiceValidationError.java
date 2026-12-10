package com.smartdocs.backend.dtos.validation;

public record InvoiceValidationError(
        String field,
        String code,
        String message,
        Severity severity) {

    public enum Severity {
        ERROR,
        WARNING,
    }
}
