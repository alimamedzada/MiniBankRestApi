package com.company.MiniBankWebAppByUsingRest.transaction.service.inter;

import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionHistoryResponseDTO;

public interface TransactionHistoryQueryServiceInter {

    TransactionHistoryResponseDTO getFilteredHistory(
            String username,
            String keyword,
            String date,
            String type
    );
}
