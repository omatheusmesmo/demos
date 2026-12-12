package dev.omatheusmesmo.demos.invoicing.api;

import dev.omatheusmesmo.demos.invoicing.domain.Invoice;
import dev.omatheusmesmo.demos.invoicing.domain.InvoiceLine;
import dev.omatheusmesmo.demos.invoicing.service.Dates;
import java.math.BigDecimal;
import java.util.List;

public record InvoiceDto(
        Long id,
        String reference,
        String customerCode,
        String issueDate,
        List<LineDto> lines,
        BigDecimal subtotal,
        BigDecimal discount,
        BigDecimal total) {

    public static InvoiceDto of(Invoice invoice) {
        return new InvoiceDto(
                invoice.getId(),
                invoice.getReference(),
                invoice.getCustomer().getCode(),
                Dates.format(invoice.getIssueDate()),
                invoice.getLines().stream().map(LineDto::of).toList(),
                invoice.getSubtotal(),
                invoice.getDiscount(),
                invoice.getTotal());
    }

    public record LineDto(String sku, int quantity, BigDecimal unitPrice, BigDecimal amount) {

        static LineDto of(InvoiceLine line) {
            return new LineDto(line.getSku(), line.getQuantity(), line.getUnitPrice(), line.amount());
        }
    }
}
