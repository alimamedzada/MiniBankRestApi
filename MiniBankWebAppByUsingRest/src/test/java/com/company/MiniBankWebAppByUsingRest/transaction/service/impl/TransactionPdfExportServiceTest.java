package com.company.MiniBankWebAppByUsingRest.transaction.service.impl;

import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomersDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionDTO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TransactionPdfExportServiceTest {

    private final TransactionPdfExportServiceImpl pdfService = new TransactionPdfExportServiceImpl();

    @Test
    void generateStatementPdf_ShouldReturnValidPdf_WhenTransactionsPresent() {
        CustomersDTO customer = new CustomersDTO();
        customer.setCustomerId("CUST-001");
        customer.setName("Ali");
        customer.setSurname("Mamedzada");
        customer.setUsername("ali.032");

        TransactionDTO outgoing = new TransactionDTO();
        outgoing.setId("TX-1");
        outgoing.setFromAccountId("AZ21NABZ00000000137010001944");
        outgoing.setToIban("AZ21NABZ00000000137010009999");
        outgoing.setAmount(new BigDecimal("125.50"));
        outgoing.setDescription("Rent payment");
        outgoing.setTransactionType("OUTGOING");
        outgoing.setTransactionDate(LocalDateTime.of(2026, 12, 26, 14, 15));

        TransactionDTO incoming = new TransactionDTO();
        incoming.setId("TX-2");
        incoming.setFromAccountId("AZ21NABZ00000000137010008888");
        incoming.setToIban("AZ21NABZ00000000137010001944");
        incoming.setAmount(new BigDecimal("500.00"));
        incoming.setDescription(null);
        incoming.setTransactionType("INCOMING");
        incoming.setTransactionDate(LocalDateTime.of(2026, 12, 25, 10, 0));

        byte[] pdf = pdfService.generateStatementPdf(
                customer, List.of(outgoing, incoming), null, null, "ALL");

        assertNotNull(pdf);
        assertTrue(pdf.length > 500);
        String header = new String(pdf, 0, 5, StandardCharsets.US_ASCII);
        assertEquals("%PDF-", header);
    }

    @Test
    void generateStatementPdf_ShouldReturnValidPdf_WhenTransactionsEmpty() {
        CustomersDTO customer = new CustomersDTO();
        customer.setCustomerId("CUST-002");
        customer.setUsername("empty_user");

        byte[] pdf = pdfService.generateStatementPdf(
                customer, List.of(), "coffee", "2026-12-26", "OUTGOING");

        assertNotNull(pdf);
        assertTrue(pdf.length > 300);
        String header = new String(pdf, 0, 5, StandardCharsets.US_ASCII);
        assertEquals("%PDF-", header);
    }
}
