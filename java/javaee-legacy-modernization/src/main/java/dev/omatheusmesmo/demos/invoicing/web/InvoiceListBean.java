package dev.omatheusmesmo.demos.invoicing.web;

import dev.omatheusmesmo.demos.invoicing.api.InvoiceDto;
import dev.omatheusmesmo.demos.invoicing.domain.Invoice;
import dev.omatheusmesmo.demos.invoicing.service.InvoiceService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.util.ArrayList;
import java.util.List;

@Named("invoiceList")
@RequestScoped
public class InvoiceListBean {

    @Inject
    private InvoiceService service;

    public List<InvoiceDto> getInvoices() {
        List<InvoiceDto> result = new ArrayList<InvoiceDto>();
        for (Invoice invoice : service.list()) {
            result.add(InvoiceDto.of(invoice));
        }
        return result;
    }

    public String getJavaVersion() {
        return System.getProperty("java.version");
    }
}
