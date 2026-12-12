package dev.omatheusmesmo.demos.invoicing.web;

import dev.omatheusmesmo.demos.invoicing.api.InvoiceDto;
import dev.omatheusmesmo.demos.invoicing.domain.Invoice;
import dev.omatheusmesmo.demos.invoicing.service.InvoiceService;
import io.quarkus.qute.Template;
import jakarta.inject.Inject;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@WebServlet(urlPatterns = "/invoices.xhtml")
public class InvoicePageServlet extends HttpServlet {

    @Inject
    Template invoices;

    @Inject
    InvoiceService service;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        List<InvoiceDto> dtos = new ArrayList<>();
        for (Invoice invoice : service.list()) {
            dtos.add(InvoiceDto.of(invoice));
        }
        String html = invoices
                .data("invoices", dtos)
                .data("javaVersion", System.getProperty("java.version"))
                .render();
        resp.setContentType("text/html;charset=UTF-8");
        resp.getWriter().write(html);
    }
}
