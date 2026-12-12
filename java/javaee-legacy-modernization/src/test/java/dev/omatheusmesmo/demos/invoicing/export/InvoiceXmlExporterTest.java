package dev.omatheusmesmo.demos.invoicing.export;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.omatheusmesmo.demos.invoicing.domain.Customer;
import dev.omatheusmesmo.demos.invoicing.domain.CustomerTier;
import dev.omatheusmesmo.demos.invoicing.domain.Invoice;
import dev.omatheusmesmo.demos.invoicing.domain.InvoiceLine;
import dev.omatheusmesmo.demos.invoicing.service.Dates;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

public class InvoiceXmlExporterTest {

    @Test
    public void exportsAnInvoiceAsXml() {
        Invoice invoice = new Invoice();
        invoice.setId(7L);
        invoice.setReference("SU5WLTctQUNNRQ==");
        invoice.setCustomer(new Customer("ACME", "Acme Corporation", CustomerTier.GOLD));
        invoice.setIssueDate(Dates.parse("2026-12-01"));
        invoice.addLine(new InvoiceLine("WIDGET", 3, new BigDecimal("10.50")));
        invoice.setSubtotal(new BigDecimal("31.50"));
        invoice.setDiscount(new BigDecimal("3.15"));
        invoice.setTotal(new BigDecimal("28.35"));

        String expected = """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <invoice reference="SU5WLTctQUNNRQ==">
                    <customer>ACME</customer>
                    <issueDate>2026-12-01</issueDate>
                    <lines>
                        <line sku="WIDGET" quantity="3" unitPrice="10.50" amount="31.50"/>
                    </lines>
                    <subtotal>31.50</subtotal>
                    <discount>3.15</discount>
                    <total>28.35</total>
                </invoice>
                """;
        assertEquals(expected, InvoiceXmlExporter.toXml(invoice));
    }
}
