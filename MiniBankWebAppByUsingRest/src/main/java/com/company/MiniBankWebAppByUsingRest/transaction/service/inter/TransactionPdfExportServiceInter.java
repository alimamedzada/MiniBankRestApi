package com.company.MiniBankWebAppByUsingRest.transaction.service.inter;

import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomersDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionDTO;

import java.util.List;

public interface TransactionPdfExportServiceInter {

    byte[] generateStatementPdf(
            CustomersDTO customer,
            List<TransactionDTO> transactions,
            String keyword,
            String date,
            String type
    );
}
