package com.company.MiniBankWebAppByUsingRest.transaction.controller;

import com.company.MiniBankByUsingSpring.exception.InvalidAuthenticationException;
import com.company.MiniBankWebAppByUsingRest.common.dto.ApiResponse;
import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomersDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionHistoryResponseDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.service.inter.TransactionHistoryQueryServiceInter;
import com.company.MiniBankWebAppByUsingRest.transaction.service.inter.TransactionPdfExportServiceInter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.security.Principal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionHistoryRestControllerTest {

    @Mock
    private TransactionHistoryQueryServiceInter historyQueryService;

    @Mock
    private TransactionPdfExportServiceInter pdfExportService;

    @InjectMocks
    private TransactionHistoryRestController transactionHistoryRestController;

    @Test
    void showTransactionHistoryPage_ShouldDelegateToQueryService() {
        TransactionHistoryResponseDTO expected = new TransactionHistoryResponseDTO();
        Principal principal = () -> "john_doe";

        when(historyQueryService.getFilteredHistory("john_doe", "coffee", "2026-05-10", "outgoing"))
                .thenReturn(expected);

        ResponseEntity<ApiResponse<TransactionHistoryResponseDTO>> response = transactionHistoryRestController.showTransactionHistoryPage(
                "coffee", "2026-05-10", "outgoing", principal);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(expected, response.getBody().getObj());
    }

    @Test
    void exportTransactionHistoryPdf_ShouldReturnPdfWithAttachmentHeaders() {
        CustomersDTO customer = new CustomersDTO();
        customer.setUsername("john_doe");
        TransactionDTO tx = new TransactionDTO();
        TransactionHistoryResponseDTO history = new TransactionHistoryResponseDTO();
        history.setCustomer(customer);
        history.setFilteredList(List.of(tx));

        byte[] fakePdf = "%PDF-1.4 test".getBytes();
        Principal principal = () -> "john_doe";

        when(historyQueryService.getFilteredHistory("john_doe", "rent", "2026-12-26", "OUTGOING"))
                .thenReturn(history);
        when(pdfExportService.generateStatementPdf(customer, List.of(tx), "rent", "2026-12-26", "OUTGOING"))
                .thenReturn(fakePdf);

        ResponseEntity<byte[]> response = transactionHistoryRestController.exportTransactionHistoryPdf(
                "rent", "2026-12-26", "OUTGOING", principal);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(MediaType.APPLICATION_PDF, response.getHeaders().getContentType());
        assertNotNull(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION));
        assertTrue(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION).contains("attachment"));
        assertTrue(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION).contains(".pdf"));
        assertEquals("no-store", response.getHeaders().getCacheControl());
        assertArrayEquals(fakePdf, response.getBody());
    }

    @Test
    void endpoints_ShouldThrowException_WhenPrincipalIsNull() {
        assertThrows(InvalidAuthenticationException.class,
                () -> transactionHistoryRestController.showTransactionHistoryPage(null, null, null, null));
        assertThrows(InvalidAuthenticationException.class,
                () -> transactionHistoryRestController.exportTransactionHistoryPdf(null, null, null, null));
        verifyNoInteractions(historyQueryService, pdfExportService);
    }
}
