package com.smartdocs.backend.exception;

public class PasswordProtectedPdfException extends RuntimeException {
    public PasswordProtectedPdfException(String message) {
        super(message);
    }
}
