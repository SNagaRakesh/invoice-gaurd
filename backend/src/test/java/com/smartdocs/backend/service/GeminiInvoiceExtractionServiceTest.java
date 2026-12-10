
package com.smartdocs.backend.service;

import com.smartdocs.backend.config.ChatClientConfig;
import com.smartdocs.backend.dtos.extraction.InvoiceExtractionResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(
        classes = GeminiInvoiceExtractionServiceTest.TestConfig.class,
        properties = {
                "spring.docker.compose.enabled=false"
        }
)
class GeminiInvoiceExtractionServiceTest {

    @Autowired
    private GeminiInvoiceExtractionService service;

    @Test
    void shouldExtractStructuredInvoiceData() {

        String invoiceText = """
                TAX INVOICE

                Vendor Name: ABC Technologies Pvt Ltd
                Invoice Number: INV-2026-001
                Invoice Date: 2026-12-01
                Due Date: 2026-12-15

                Currency: INR

                Items:
                1. Laptop - Quantity: 2
                   Unit Price: 50000
                   Amount: 100000

                2. Mouse - Quantity: 2
                   Unit Price: 1000
                   Amount: 2000

                Subtotal: 102000
                Tax Amount: 18360
                Total Amount: 120360
                """;

        InvoiceExtractionResult result =
                service.extractInvoiceData(invoiceText);

        assertNotNull(result);

        System.out.println("Gemini Extraction Result:");
        System.out.println(result);
    }

    @EnableAutoConfiguration(
            excludeName = {
                    "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
                    "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration",
                    "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration",
                    "org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration"
            }
    )
    @Import({
            ChatClientConfig.class,
            GeminiInvoiceExtractionService.class
    })
    static class TestConfig {
    }
}
