package com.smartdocs.backend.controller;

import com.smartdocs.backend.dtos.processing.InvoiceProcessingResult;
import com.smartdocs.backend.dtos.review.InvoiceApprovalRequest;
import com.smartdocs.backend.dtos.review.InvoiceReviewResponse;
import com.smartdocs.backend.service.InvoiceProcessingService;
import com.smartdocs.backend.service.InvoiceReviewService;
import com.smartdocs.backend.validation.PdfValidator;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@CrossOrigin(origins = "http://localhost:5173")
@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private final InvoiceProcessingService invoiceProcessingService;
    private final PdfValidator pdfValidator;
    private final InvoiceReviewService invoiceReviewService;

    public InvoiceController(InvoiceProcessingService invoiceProcessingService,
                             PdfValidator pdfValidator,
                             InvoiceReviewService invoiceReviewService) {
        this.invoiceProcessingService = invoiceProcessingService;
        this.pdfValidator = pdfValidator;
        this.invoiceReviewService = invoiceReviewService;
    }

    @PostMapping(
            value = "/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<Map<String, String>> uploadInvoice(
            @RequestParam("file")
            MultipartFile file) throws IOException {

        pdfValidator.validate(file);

        InvoiceProcessingResult response =
                invoiceProcessingService.processInvoice(file.getBytes());

        String invoiceId = invoiceReviewService.store(response);

        return ResponseEntity.ok(
                Map.of(
                        "id", invoiceId,
                        "message", "Invoice processed successfully"
                )
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<InvoiceReviewResponse> getInvoiceForReview(
            @PathVariable String id) {

        InvoiceReviewResponse response =
                invoiceReviewService.get(id);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<Map<String, Object>> approveInvoice(
            @PathVariable String id,
            @RequestBody InvoiceApprovalRequest request) {

        Long invoiceId = invoiceReviewService.approve(id, request);

        return ResponseEntity.ok(
                Map.of(
                        "id", invoiceId,
                        "message", "Invoice approved and saved successfully"
                )
        );
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<Map<String, String>> rejectInvoice(
            @PathVariable String id) {

        invoiceReviewService.reject(id);

        return ResponseEntity.ok(
                Map.of("message", "Invoice rejected successfully")
        );
    }
}
