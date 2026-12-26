package com.company.MiniBankWebAppByUsingRest.transaction.service.impl;

import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomersDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.service.inter.TransactionPdfExportServiceInter;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

@Service
public class TransactionPdfExportServiceImpl implements TransactionPdfExportServiceInter {

    private static final DateTimeFormatter GENERATED_AT_FORMATTER =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);

    private static final Color PRIMARY_NAVY = new Color(13, 71, 161);
    private static final Color TABLE_HEADER_BG = new Color(30, 64, 175);
    private static final Color SOFT_PANEL_BG = new Color(241, 245, 249);
    private static final Color ZEBRA_ROW_BG = new Color(248, 250, 252);
    private static final Color BORDER_GRAY = new Color(226, 232, 240);
    private static final Color TEXT_DARK = new Color(15, 23, 42);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);
    private static final Color OUTGOING_RED = new Color(220, 38, 38);
    private static final Color INCOMING_GREEN = new Color(22, 163, 74);
    private static final Color INTERNAL_BLUE = new Color(37, 99, 235);

    @Override
    public byte[] generateStatementPdf(
            CustomersDTO customer,
            List<TransactionDTO> transactions,
            String keyword,
            String date,
            String type) {
        List<TransactionDTO> safeTransactions = transactions != null ? transactions : Collections.emptyList();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 32, 32, 32, 36);
            PdfWriter.getInstance(document, outputStream);
            document.open();

            addHeaderBanner(document);
            addCustomerAndFilterInfo(document, customer, keyword, date, type);
            addSummaryStrip(document, safeTransactions);
            addTransactionsTable(document, safeTransactions);
            addFooterNote(document);

            document.close();
            return outputStream.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate transaction statement PDF.", ex);
        }
    }

    private void addHeaderBanner(Document document) throws DocumentException {
        PdfPTable banner = new PdfPTable(new float[]{65f, 35f});
        banner.setWidthPercentage(100);
        banner.setSpacingAfter(14f);

        Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.WHITE);
        Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(219, 234, 254));
        Font metaFont = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, new Color(226, 232, 240));

        Paragraph leftText = new Paragraph();
        leftText.add(new Chunk("MINIBANK\n", brandFont));
        leftText.add(new Chunk("Official Transaction History Statement", subtitleFont));

        PdfPCell leftCell = new PdfPCell(leftText);
        leftCell.setBackgroundColor(PRIMARY_NAVY);
        leftCell.setBorder(Rectangle.NO_BORDER);
        leftCell.setPadding(14f);
        leftCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        Paragraph rightText = new Paragraph();
        rightText.setAlignment(Element.ALIGN_RIGHT);
        rightText.add(new Chunk("Generated On\n", metaFont));
        rightText.add(new Chunk(
                LocalDateTime.now().format(GENERATED_AT_FORMATTER),
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, Color.WHITE)));

        PdfPCell rightCell = new PdfPCell(rightText);
        rightCell.setBackgroundColor(PRIMARY_NAVY);
        rightCell.setBorder(Rectangle.NO_BORDER);
        rightCell.setPadding(14f);
        rightCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        rightCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        banner.addCell(leftCell);
        banner.addCell(rightCell);
        document.add(banner);
    }

    private void addCustomerAndFilterInfo(
            Document document,
            CustomersDTO customer,
            String keyword,
            String date,
            String type) throws DocumentException {
        PdfPTable infoTable = new PdfPTable(new float[]{50f, 50f});
        infoTable.setWidthPercentage(100);
        infoTable.setSpacingAfter(12f);

        Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, TEXT_MUTED);
        Font valueFont = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, TEXT_DARK);

        String fullName = customer != null
                ? (safeText(customer.getName()) + " " + safeText(customer.getSurname())).trim()
                : "N/A";
        String username = customer != null && customer.getUsername() != null ? customer.getUsername() : "N/A";
        String customerId = customer != null && customer.getCustomerId() != null ? customer.getCustomerId() : "N/A";

        Paragraph holderParagraph = new Paragraph();
        holderParagraph.setLeading(14f);
        holderParagraph.add(new Chunk("ACCOUNT HOLDER\n", labelFont));
        holderParagraph.add(new Chunk(fullName.isEmpty() ? username : fullName, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10.5f, TEXT_DARK)));
        holderParagraph.add(new Chunk("\nUsername: @" + username + "\nCustomer ID: " + customerId, valueFont));

        PdfPCell leftCell = new PdfPCell(holderParagraph);
        leftCell.setBackgroundColor(SOFT_PANEL_BG);
        leftCell.setBorderColor(BORDER_GRAY);
        leftCell.setPadding(10f);

        String displayType = (type == null || type.isBlank()) ? "ALL" : type.trim().toUpperCase(Locale.ENGLISH);
        String displayDate = (date == null || date.isBlank()) ? "All Dates" : date.trim();
        String displayKeyword = (keyword == null || keyword.isBlank()) ? "None" : keyword.trim();

        Paragraph filterParagraph = new Paragraph();
        filterParagraph.setLeading(14f);
        filterParagraph.add(new Chunk("APPLIED FILTERS\n", labelFont));
        filterParagraph.add(new Chunk("Type: " + displayType + "\n", valueFont));
        filterParagraph.add(new Chunk("Date: " + displayDate + "\n", valueFont));
        filterParagraph.add(new Chunk("Search: " + displayKeyword, valueFont));

        PdfPCell rightCell = new PdfPCell(filterParagraph);
        rightCell.setBackgroundColor(SOFT_PANEL_BG);
        rightCell.setBorderColor(BORDER_GRAY);
        rightCell.setPadding(10f);

        infoTable.addCell(leftCell);
        infoTable.addCell(rightCell);
        document.add(infoTable);
    }

    private void addSummaryStrip(Document document, List<TransactionDTO> transactions) throws DocumentException {
        BigDecimal totalIncoming = BigDecimal.ZERO;
        BigDecimal totalOutgoing = BigDecimal.ZERO;

        for (TransactionDTO t : transactions) {
            BigDecimal amount = t.getAmount() != null ? t.getAmount() : BigDecimal.ZERO;
            if ("INCOMING".equalsIgnoreCase(t.getTransactionType())) {
                totalIncoming = totalIncoming.add(amount);
            } else if ("OUTGOING".equalsIgnoreCase(t.getTransactionType())) {
                totalOutgoing = totalOutgoing.add(amount);
            }
        }

        PdfPTable summaryTable = new PdfPTable(new float[]{33.3f, 33.3f, 33.4f});
        summaryTable.setWidthPercentage(100);
        summaryTable.setSpacingAfter(14f);

        summaryTable.addCell(buildSummaryCard("TOTAL TRANSACTIONS", String.valueOf(transactions.size()), TEXT_DARK));
        summaryTable.addCell(buildSummaryCard("TOTAL INCOMING", "+ " + formatAmount(totalIncoming) + " AZN", INCOMING_GREEN));
        summaryTable.addCell(buildSummaryCard("TOTAL OUTGOING", "- " + formatAmount(totalOutgoing) + " AZN", OUTGOING_RED));

        document.add(summaryTable);
    }

    private PdfPCell buildSummaryCard(String label, String value, Color valueColor) {
        Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, TEXT_MUTED);
        Font valueFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11f, valueColor);

        Paragraph p = new Paragraph();
        p.setLeading(15f);
        p.add(new Chunk(label + "\n", labelFont));
        p.add(new Chunk(value, valueFont));

        PdfPCell cell = new PdfPCell(p);
        cell.setBackgroundColor(Color.WHITE);
        cell.setBorderColor(BORDER_GRAY);
        cell.setPadding(9f);
        return cell;
    }

    private void addTransactionsTable(Document document, List<TransactionDTO> transactions) throws DocumentException {
        if (transactions.isEmpty()) {
            PdfPTable emptyBox = new PdfPTable(1);
            emptyBox.setWidthPercentage(100);
            emptyBox.setSpacingAfter(16f);

            PdfPCell emptyCell = new PdfPCell(new Phrase(
                    "No transactions found for the selected criteria.",
                    FontFactory.getFont(FontFactory.HELVETICA, 10, TEXT_MUTED)));
            emptyCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            emptyCell.setPadding(24f);
            emptyCell.setBackgroundColor(ZEBRA_ROW_BG);
            emptyCell.setBorderColor(BORDER_GRAY);
            emptyBox.addCell(emptyCell);
            document.add(emptyBox);
            return;
        }

        PdfPTable table = new PdfPTable(new float[]{17f, 19f, 19f, 21f, 11f, 13f});
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        table.setSpacingAfter(16f);

        String[] headers = {"Date", "From Account", "To IBAN", "Description", "Type", "Amount"};
        for (int i = 0; i < headers.length; i++) {
            PdfPCell headerCell = new PdfPCell(new Phrase(
                    headers[i],
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, Color.WHITE)));
            headerCell.setBackgroundColor(TABLE_HEADER_BG);
            headerCell.setBorderColor(TABLE_HEADER_BG);
            headerCell.setPaddingTop(8f);
            headerCell.setPaddingBottom(8f);
            headerCell.setPaddingLeft(6f);
            headerCell.setPaddingRight(6f);
            if (i == 5) {
                headerCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            }
            table.addCell(headerCell);
        }

        Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 8f, TEXT_DARK);
        Font mutedFont = FontFactory.getFont(FontFactory.HELVETICA, 7.8f, TEXT_MUTED);

        for (int i = 0; i < transactions.size(); i++) {
            TransactionDTO t = transactions.get(i);
            Color rowBg = (i % 2 == 1) ? ZEBRA_ROW_BG : Color.WHITE;

            String type = safeText(t.getTransactionType()).toUpperCase(Locale.ENGLISH);
            Color typeColor = resolveTypeColor(type);
            String sign = "OUTGOING".equals(type) ? "- " : ("INCOMING".equals(type) ? "+ " : "");

            table.addCell(buildBodyCell(safeText(t.getFormattedDate()), mutedFont, rowBg, Element.ALIGN_LEFT));
            table.addCell(buildBodyCell(safeText(t.getFromAccountId()), cellFont, rowBg, Element.ALIGN_LEFT));
            table.addCell(buildBodyCell(safeText(t.getToIban()), cellFont, rowBg, Element.ALIGN_LEFT));
            table.addCell(buildBodyCell(
                    t.getDescription() != null && !t.getDescription().isBlank() ? t.getDescription() : "-",
                    cellFont, rowBg, Element.ALIGN_LEFT));
            table.addCell(buildBodyCell(
                    type.isEmpty() ? "-" : type,
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.8f, typeColor),
                    rowBg,
                    Element.ALIGN_LEFT));
            table.addCell(buildBodyCell(
                    sign + formatAmount(t.getAmount()) + " AZN",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.2f, typeColor),
                    rowBg,
                    Element.ALIGN_RIGHT));
        }

        document.add(table);
    }

    private PdfPCell buildBodyCell(String text, Font font, Color bgColor, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bgColor);
        cell.setBorderColor(BORDER_GRAY);
        cell.setPaddingTop(6.5f);
        cell.setPaddingBottom(6.5f);
        cell.setPaddingLeft(6f);
        cell.setPaddingRight(6f);
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        return cell;
    }

    private void addFooterNote(Document document) throws DocumentException {
        Paragraph footer = new Paragraph(
                "This statement was generated electronically by MiniBank and is valid without a physical signature.",
                FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, TEXT_MUTED));
        footer.setAlignment(Element.ALIGN_CENTER);
        document.add(footer);
    }

    private Color resolveTypeColor(String type) {
        if ("OUTGOING".equals(type)) {
            return OUTGOING_RED;
        }
        if ("INCOMING".equals(type)) {
            return INCOMING_GREEN;
        }
        return INTERNAL_BLUE;
    }

    private String formatAmount(BigDecimal amount) {
        BigDecimal safe = amount != null ? amount : BigDecimal.ZERO;
        return safe.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String safeText(String value) {
        return value != null ? value : "";
    }
}
