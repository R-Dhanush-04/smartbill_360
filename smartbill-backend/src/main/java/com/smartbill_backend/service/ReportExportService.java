
package com.smartbill_backend.service;

import com.smartbill_backend.dto.GstSummaryResponse;
import com.smartbill_backend.dto.Gstr1InvoiceResponse;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.List;

@Service
public class ReportExportService {

    // ==========================================
    // GST SUMMARY - PDF EXPORT
    // ==========================================

    public byte[] exportGstSummaryPdf(GstSummaryResponse report)
            throws Exception {

        ByteArrayOutputStream outputStream =
                new ByteArrayOutputStream();

        Document document = new Document(PageSize.A4);

        PdfWriter.getInstance(document, outputStream);

        document.open();

        Font titleFont = new Font(Font.HELVETICA, 18, Font.BOLD);
        Font normalFont = new Font(Font.HELVETICA, 11);
        Font headerFont = new Font(Font.HELVETICA, 11, Font.BOLD);

        document.add(new Paragraph(
                "SMARTBILL 360 - GST SUMMARY REPORT",
                titleFont
        ));

        document.add(new Paragraph(" "));
        document.add(new Paragraph(
                "Start Date: " + report.getStartDate(),
                normalFont
        ));

        document.add(new Paragraph(
                "End Date: " + report.getEndDate(),
                normalFont
        ));

        document.add(new Paragraph(" "));

        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);

        addPdfHeader(table, "Description", headerFont);
        addPdfHeader(table, "Amount", headerFont);

        addPdfRow(table, "Invoice Count",
                String.valueOf(report.getInvoiceCount()),
                normalFont);

        addPdfRow(table, "Taxable Value",
                money(report.getTaxableValue()),
                normalFont);

        addPdfRow(table, "CGST",
                money(report.getCgstAmount()),
                normalFont);

        addPdfRow(table, "SGST",
                money(report.getSgstAmount()),
                normalFont);

        addPdfRow(table, "IGST",
                money(report.getIgstAmount()),
                normalFont);

        addPdfRow(table, "Total GST",
                money(report.getTotalGstAmount()),
                normalFont);

        addPdfRow(table, "Total Invoice Value",
                money(report.getTotalInvoiceValue()),
                normalFont);

        document.add(table);

        document.close();

        return outputStream.toByteArray();
    }


    // ==========================================
    // GSTR1 - PDF EXPORT
    // ==========================================

    public byte[] exportGstr1Pdf(
            List<Gstr1InvoiceResponse> invoices)
            throws Exception {

        ByteArrayOutputStream outputStream =
                new ByteArrayOutputStream();

        Document document = new Document(PageSize.A3.rotate());

        PdfWriter.getInstance(document, outputStream);

        document.open();

        Font titleFont = new Font(Font.HELVETICA, 18, Font.BOLD);
        Font headerFont = new Font(Font.HELVETICA, 9, Font.BOLD);
        Font normalFont = new Font(Font.HELVETICA, 8);

        document.add(new Paragraph(
                "SMARTBILL 360 - GSTR-1 INVOICE REPORT",
                titleFont
        ));

        document.add(new Paragraph(" "));

        PdfPTable table = new PdfPTable(12);
        table.setWidthPercentage(100);

        addPdfHeader(table, "Invoice No", headerFont);
        addPdfHeader(table, "Invoice Date", headerFont);
        addPdfHeader(table, "Customer", headerFont);
        addPdfHeader(table, "GSTIN", headerFont);
        addPdfHeader(table, "Place of Supply", headerFont);
        addPdfHeader(table, "Taxable Value", headerFont);
        addPdfHeader(table, "CGST", headerFont);
        addPdfHeader(table, "SGST", headerFont);
        addPdfHeader(table, "IGST", headerFont);
        addPdfHeader(table, "Total GST", headerFont);
        addPdfHeader(table, "Invoice Value", headerFont);
        addPdfHeader(table, "Invoice ID", headerFont);

        if (invoices != null) {

            for (Gstr1InvoiceResponse invoice : invoices) {

                addPdfCell(table, invoice.getInvoiceNumber(), normalFont);
                addPdfCell(table, String.valueOf(invoice.getInvoiceDate()), normalFont);
                addPdfCell(table, invoice.getCustomerName(), normalFont);
                addPdfCell(table, invoice.getCustomerGstNumber(), normalFont);
                addPdfCell(table, invoice.getPlaceOfSupplyStateCode(), normalFont);

                addPdfCell(table, money(invoice.getTaxableAmount()), normalFont);
                addPdfCell(table, money(invoice.getCgstAmount()), normalFont);
                addPdfCell(table, money(invoice.getSgstAmount()), normalFont);
                addPdfCell(table, money(invoice.getIgstAmount()), normalFont);
                addPdfCell(table, money(invoice.getTotalGstAmount()), normalFont);
                addPdfCell(table, money(invoice.getTotalInvoiceValue()), normalFont);

                addPdfCell(table, String.valueOf(invoice.getInvoiceId()), normalFont);
            }
        }

        document.add(table);

        document.close();

        return outputStream.toByteArray();
    }


    // ==========================================
    // GST SUMMARY - EXCEL EXPORT
    // ==========================================

    public byte[] exportGstSummaryExcel(
            GstSummaryResponse report)
            throws Exception {

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream =
                     new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("GST Summary");

            Row titleRow = sheet.createRow(0);
            titleRow.createCell(0).setCellValue(
                    "SMARTBILL 360 - GST SUMMARY REPORT"
            );

            Row dateRow = sheet.createRow(2);
            dateRow.createCell(0).setCellValue("Start Date");
            dateRow.createCell(1).setCellValue(
                    String.valueOf(report.getStartDate())
            );

            Row endDateRow = sheet.createRow(3);
            endDateRow.createCell(0).setCellValue("End Date");
            endDateRow.createCell(1).setCellValue(
                    String.valueOf(report.getEndDate())
            );

            Row headerRow = sheet.createRow(5);
            headerRow.createCell(0).setCellValue("Description");
            headerRow.createCell(1).setCellValue("Value");

            createExcelRow(sheet, 6, "Invoice Count",
                    String.valueOf(report.getInvoiceCount()));

            createExcelRow(sheet, 7, "Taxable Value",
                    money(report.getTaxableValue()));

            createExcelRow(sheet, 8, "CGST",
                    money(report.getCgstAmount()));

            createExcelRow(sheet, 9, "SGST",
                    money(report.getSgstAmount()));

            createExcelRow(sheet, 10, "IGST",
                    money(report.getIgstAmount()));

            createExcelRow(sheet, 11, "Total GST",
                    money(report.getTotalGstAmount()));

            createExcelRow(sheet, 12, "Total Invoice Value",
                    money(report.getTotalInvoiceValue()));

            sheet.autoSizeColumn(0);
            sheet.autoSizeColumn(1);

            workbook.write(outputStream);

            return outputStream.toByteArray();
        }
    }


    // ==========================================
    // GSTR1 - EXCEL EXPORT
    // ==========================================

    public byte[] exportGstr1Excel(
            List<Gstr1InvoiceResponse> invoices)
            throws Exception {

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream =
                     new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("GSTR1 Report");

            Row titleRow = sheet.createRow(0);
            titleRow.createCell(0).setCellValue(
                    "SMARTBILL 360 - GSTR-1 REPORT"
            );

            Row headerRow = sheet.createRow(2);

            String[] headers = {
                    "Invoice ID",
                    "Invoice Number",
                    "Invoice Date",
                    "Customer Name",
                    "Customer GSTIN",
                    "Place Of Supply",
                    "Taxable Amount",
                    "CGST",
                    "SGST",
                    "IGST",
                    "Total GST",
                    "Invoice Value"
            };

            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
            }

            int rowNumber = 3;

            if (invoices != null) {

                for (Gstr1InvoiceResponse invoice : invoices) {

                    Row row = sheet.createRow(rowNumber++);

                    setCell(row, 0, String.valueOf(invoice.getInvoiceId()));
                    setCell(row, 1, invoice.getInvoiceNumber());
                    setCell(row, 2, String.valueOf(invoice.getInvoiceDate()));
                    setCell(row, 3, invoice.getCustomerName());
                    setCell(row, 4, invoice.getCustomerGstNumber());
                    setCell(row, 5, invoice.getPlaceOfSupplyStateCode());

                    setCell(row, 6, money(invoice.getTaxableAmount()));
                    setCell(row, 7, money(invoice.getCgstAmount()));
                    setCell(row, 8, money(invoice.getSgstAmount()));
                    setCell(row, 9, money(invoice.getIgstAmount()));
                    setCell(row, 10, money(invoice.getTotalGstAmount()));
                    setCell(row, 11, money(invoice.getTotalInvoiceValue()));
                }
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(outputStream);

            return outputStream.toByteArray();
        }
    }


    // ==========================================
    // PDF HELPER METHODS
    // ==========================================

    private void addPdfHeader(
            PdfPTable table,
            String text,
            Font font) {

        PdfPCell cell = new PdfPCell(
                new Phrase(text, font)
        );

        cell.setPadding(5);

        table.addCell(cell);
    }


    private void addPdfRow(
            PdfPTable table,
            String label,
            String value,
            Font font) {

        addPdfCell(table, label, font);
        addPdfCell(table, value, font);
    }


    private void addPdfCell(
            PdfPTable table,
            String value,
            Font font) {

        PdfPCell cell = new PdfPCell(
                new Phrase(value == null ? "" : value, font)
        );

        cell.setPadding(5);

        table.addCell(cell);
    }


    // ==========================================
    // EXCEL HELPER METHODS
    // ==========================================

    private void createExcelRow(
            Sheet sheet,
            int rowNumber,
            String label,
            String value) {

        Row row = sheet.createRow(rowNumber);

        row.createCell(0).setCellValue(label);
        row.createCell(1).setCellValue(value);
    }


    private void setCell(
            Row row,
            int column,
            String value) {

        Cell cell = row.createCell(column);

        cell.setCellValue(value == null ? "" : value);
    }


    // ==========================================
    // COMMON HELPER METHOD
    // ==========================================

    private String money(BigDecimal amount) {

        if (amount == null) {
            return "0.00";
        }

        return amount.setScale(
                2,
                java.math.RoundingMode.HALF_UP
        ).toPlainString();
    }
}
