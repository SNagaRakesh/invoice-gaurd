package com.smartdocs.backend.validation;

import com.smartdocs.backend.exception.FileTooLargeException;
import com.smartdocs.backend.exception.InvalidPdfException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;

@Component
public class PdfValidator {

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    public void validate(MultipartFile file) {


        if (file == null) {
            throw new InvalidPdfException("No file was uploaded.");
        }

        if (file.isEmpty()) {
            throw new InvalidPdfException("Uploaded file is empty.");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new FileTooLargeException("File size exceeds the maximum allowed limit of 10 MB.");
        }

        String fileName = file.getOriginalFilename();

        if(fileName == null || fileName.isBlank()) {
            throw new InvalidPdfException("File must have a valid filename.");
        }

        String contentType = file.getContentType();
        if (contentType != null && !contentType.equalsIgnoreCase("application/pdf")) {
            throw new InvalidPdfException("Uploaded file is not PDF, only pdf files are supported.");
        }

        if (!fileName.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new InvalidPdfException("only pdf files are supported.");
        }
    }
}
