package com.smartdocs.backend.controller;

import com.smartdocs.backend.dtos.InvoiceUploadResponse;
import com.smartdocs.backend.service.PdfExtractionService;
import com.smartdocs.backend.validation.PdfValidator;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/invoice")
public class InvoiceController {
    private final PdfExtractionService pdfExtractionService;
    private final PdfValidator pdfValidator;

    public InvoiceController(PdfExtractionService pdfExtractionService,
                             PdfValidator pdfValidator) {
        this.pdfExtractionService = pdfExtractionService;
        this.pdfValidator = pdfValidator;
    }

    @PostMapping(
            value = "/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<InvoiceUploadResponse> uploadInvoice(
            @RequestParam("file")MultipartFile file) throws IOException {

        pdfValidator.validate(file);

        String extractedText = pdfExtractionService.extractText(file.getBytes());

        InvoiceUploadResponse response = new InvoiceUploadResponse(
                file.getOriginalFilename(), extractedText);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
