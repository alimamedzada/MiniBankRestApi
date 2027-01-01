package com.company.MiniBankWebAppByUsingRest.transaction.controller;

import com.company.MiniBankByUsingSpring.exception.InvalidAuthenticationException;
import com.company.MiniBankWebAppByUsingRest.common.dto.ApiResponse;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionHistoryResponseDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.service.inter.TransactionHistoryQueryServiceInter;
import com.company.MiniBankWebAppByUsingRest.transaction.service.inter.TransactionPdfExportServiceInter;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.time.LocalDate;

@RestController
public class TransactionHistoryRestController {

    private final TransactionHistoryQueryServiceInter historyQueryService;
    private final TransactionPdfExportServiceInter pdfExportService;

    public TransactionHistoryRestController(TransactionHistoryQueryServiceInter historyQueryService,
                                            TransactionPdfExportServiceInter pdfExportService) {
        this.historyQueryService = historyQueryService;
        this.pdfExportService = pdfExportService;
    }

    @GetMapping("/transaction-history")
    public ResponseEntity<ApiResponse<TransactionHistoryResponseDTO>> showTransactionHistoryPage(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String type,
            Principal principal
    ) {
        String username = extractAuthenticatedUsername(principal);
        TransactionHistoryResponseDTO thDto = historyQueryService.getFilteredHistory(username, keyword, date, type);
        return ResponseEntity.ok(ApiResponse.of(thDto));
    }

    @GetMapping(value = "/transaction-history/export/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> exportTransactionHistoryPdf(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String type,
            Principal principal
    ) {
        String username = extractAuthenticatedUsername(principal);
        TransactionHistoryResponseDTO history = historyQueryService.getFilteredHistory(username, keyword, date, type);

        byte[] pdfBytes = pdfExportService.generateStatementPdf(
                history.getCustomer(),
                history.getFilteredList(),
                keyword,
                date,
                type
        );

        String filename = "minibank-statement-" + LocalDate.now() + ".pdf";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename(filename).build());
        headers.setCacheControl(CacheControl.noStore().getHeaderValue());

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }

    private String extractAuthenticatedUsername(Principal principal) {
        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            throw new InvalidAuthenticationException("Authenticated user not found!");
        }
        return principal.getName();
    }
}
