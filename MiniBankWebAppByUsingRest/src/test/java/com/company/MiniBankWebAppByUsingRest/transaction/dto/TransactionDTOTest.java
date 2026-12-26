package com.company.MiniBankWebAppByUsingRest.transaction.dto;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TransactionDTOTest {

    @Test
    void getFormattedDate_ShouldAlwaysUseEnglishMonthNames_RegardlessOfDefaultLocale() {
        Locale originalLocale = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));

            TransactionDTO dto = new TransactionDTO();
            dto.setTransactionDate(LocalDateTime.of(2026, 12, 26, 19, 20));

            assertEquals("26 Dec 2026, 19:20", dto.getFormattedDate());
        } finally {
            Locale.setDefault(originalLocale);
        }
    }

    @Test
    void getFormattedDate_ShouldReturnEmptyString_WhenDateIsNull() {
        TransactionDTO dto = new TransactionDTO();
        assertEquals("", dto.getFormattedDate());
    }
}
