package dev.omatheusmesmo.demos.invoicing.api;

import dev.omatheusmesmo.demos.invoicing.domain.Customer;
import dev.omatheusmesmo.demos.invoicing.service.InvoiceService;
import java.util.ArrayList;
import java.util.List;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@RequestScoped
@Path("/customers")
@Produces(MediaType.APPLICATION_JSON)
public class CustomerResource {

    @EJB
    InvoiceService service;

    @GET
    public List<CustomerDto> list() {
        List<CustomerDto> result = new ArrayList<CustomerDto>();
        for (Customer customer : service.customers()) {
            result.add(CustomerDto.of(customer));
        }
        return result;
    }
}
