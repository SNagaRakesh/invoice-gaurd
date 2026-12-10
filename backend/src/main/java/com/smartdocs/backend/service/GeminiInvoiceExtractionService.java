package com.smartdocs.backend.service;

import com.smartdocs.backend.dtos.extraction.InvoiceExtractionResult;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class GeminiInvoiceExtractionService {

    private final ChatClient chatClient;

    public GeminiInvoiceExtractionService(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    public InvoiceExtractionResult extractInvoiceData(String invoiceText) {
        return chatClient.prompt().system("""
                You are an invoice data extraction assistant.
                
                Extract invoice information from the provided invoice text.
                
                Follow these rules:
                1. Extract only information present in the document.
                2. Never invent or assume missing information.
                3. Return null for unavailable fields.
                4. Represent dates in ISO format (yyyy-MM-dd).
                5. Extract all available invoice line items.
                6. Preserve the original currency and numerical values.
                7. Do not calculate missing amounts.
                8. Return only the requested structured data.
                """)
                .user(invoiceText)
                .call()
                .entity(InvoiceExtractionResult.class);
    }
}
