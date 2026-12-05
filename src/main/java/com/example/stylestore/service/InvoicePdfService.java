package com.example.stylestore.service;

import com.example.stylestore.entity.CustomerOrder;
import com.example.stylestore.entity.OrderItem;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;

/**
 * Generates Indian GST-compliant Tax Invoice PDFs (CGST 6% + SGST 6% = 12% inclusive)
 * for StyleStore orders using OpenPDF.
 */
@Service
public class InvoicePdfService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    public byte[] generateGstInvoice(CustomerOrder order) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 40, 36);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(10, 15, 30));
            Font headingFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, new Color(10, 15, 30));
            Font mutedFont = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);

            Paragraph header = new Paragraph("STYLESTORE ATELIER — TAX INVOICE", brandFont);
            header.setSpacingAfter(4);
            doc.add(header);

            doc.add(new Paragraph("GSTIN: 27AABCS1429B1Z5  |  HSN: 6203 (Apparel & Accessories)", mutedFont));
            doc.add(new Paragraph("Registered Office: Ballard Estate, Fort, Mumbai 400001, Maharashtra, India", mutedFont));
            doc.add(new Paragraph(" "));

            // Order & Billing Meta
            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.setSpacingAfter(12);

            PdfPCell left = new PdfPCell();
            left.setBorder(Rectangle.BOX);
            left.setPadding(8);
            left.addElement(new Paragraph("Billed To:", headingFont));
            left.addElement(new Paragraph(safe(order.getCustomerName()), bodyFont));
            left.addElement(new Paragraph("Phone: " + safe(order.getPhoneNumber()), bodyFont));
            left.addElement(new Paragraph(safe(order.getDeliveryAddress()), mutedFont));

            PdfPCell right = new PdfPCell();
            right.setBorder(Rectangle.BOX);
            right.setPadding(8);
            right.addElement(new Paragraph("Invoice Details:", headingFont));
            right.addElement(new Paragraph("Invoice No: INV-STY-" + order.getId(), bodyFont));
            right.addElement(new Paragraph("Order ID: #" + order.getId(), bodyFont));
            String dateStr = order.getOrderDate() != null ? order.getOrderDate().format(DATE_FMT) : "Recent";
            right.addElement(new Paragraph("Date: " + dateStr, bodyFont));
            right.addElement(new Paragraph("Payment: " + safe(order.getPaymentMethod()) + " (" + safe(order.getPaymentStatus()) + ")", mutedFont));

            meta.addCell(left);
            meta.addCell(right);
            doc.add(meta);

            // Line items table
            PdfPTable table = new PdfPTable(new float[]{4f, 1.5f, 1f, 1.5f, 2f});
            table.setWidthPercentage(100);
            table.setSpacingAfter(12);

            String[] headers = {"Garment / Description", "Variant", "Qty", "Unit Price", "Amount (INR)"};
            for (String h : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(h, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE)));
                cell.setBackgroundColor(new Color(10, 15, 30));
                cell.setPadding(6);
                table.addCell(cell);
            }

            BigDecimal itemsSubtotal = BigDecimal.ZERO;
            for (OrderItem item : order.getItems()) {
                BigDecimal unit = item.getUnitPrice() != null ? item.getUnitPrice() : BigDecimal.ZERO;
                int qty = item.getQuantity() != null ? item.getQuantity() : 1;
                BigDecimal lineTotal = unit.multiply(BigDecimal.valueOf(qty));
                itemsSubtotal = itemsSubtotal.add(lineTotal);

                table.addCell(new Phrase(safe(item.getProductName()), bodyFont));
                table.addCell(new Phrase(safe(item.getSize()) + " / " + safe(item.getColor()), mutedFont));
                table.addCell(new Phrase(String.valueOf(qty), bodyFont));
                table.addCell(new Phrase("Rs. " + unit.setScale(2, RoundingMode.HALF_UP), bodyFont));
                table.addCell(new Phrase("Rs. " + lineTotal.setScale(2, RoundingMode.HALF_UP), bodyFont));
            }
            doc.add(table);

            // GST & Totals Breakdown (12% GST inclusive: Taxable = Total / 1.12)
            BigDecimal grandTotal = order.getTotalAmount() != null ? order.getTotalAmount() : itemsSubtotal;
            BigDecimal discount = order.getDiscountAmount() != null ? order.getDiscountAmount() : BigDecimal.ZERO;
            BigDecimal taxable = grandTotal.divide(new BigDecimal("1.12"), 2, RoundingMode.HALF_UP);
            BigDecimal totalGst = grandTotal.subtract(taxable);
            BigDecimal cgst = totalGst.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
            BigDecimal sgst = totalGst.subtract(cgst);

            Paragraph summary = new Paragraph();
            summary.setAlignment(Element.ALIGN_RIGHT);
            summary.add(new Phrase("Subtotal: Rs. " + itemsSubtotal.setScale(2, RoundingMode.HALF_UP) + "\n", bodyFont));
            if (discount.compareTo(BigDecimal.ZERO) > 0) {
                summary.add(new Phrase("Coupon (" + safe(order.getCouponCode()) + "): -Rs. " + discount.setScale(2, RoundingMode.HALF_UP) + "\n", bodyFont));
            }
            summary.add(new Phrase("Taxable Value: Rs. " + taxable + "\n", mutedFont));
            summary.add(new Phrase("CGST (6%): Rs. " + cgst + "  |  SGST (6%): Rs. " + sgst + "\n", mutedFont));
            summary.add(new Phrase("Grand Total (Incl. GST): Rs. " + grandTotal.setScale(2, RoundingMode.HALF_UP) + "\n", boldFont));
            doc.add(summary);

            Paragraph footer = new Paragraph("\nThis is a computer-generated GST tax invoice. Thank you for shopping with StyleStore.", mutedFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            doc.add(footer);

            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate GST invoice PDF", e);
        }
    }

    private String safe(String val) {
        return val != null ? val : "";
    }
}
