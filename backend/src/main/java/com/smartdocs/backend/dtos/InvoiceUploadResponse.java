package com.smartdocs.backend.dtos;

public class InvoiceUploadResponse {
    private String fileName;
    private String extractedText;

    public InvoiceUploadResponse(String fileName, String extractedText) {
        this.fileName = fileName;
        this.extractedText = extractedText;
    }

    public String getFileName() {
        return fileName;
    }

    public String getExtractedText() {
        return extractedText;
    }
}
