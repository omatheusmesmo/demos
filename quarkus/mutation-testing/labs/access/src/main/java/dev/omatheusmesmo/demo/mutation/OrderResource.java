package dev.omatheusmesmo.demo.mutation;

import java.util.List;

import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.constraints.NotBlank;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;

@Path("/orders")
public class OrderResource {

    @GET
    @RolesAllowed("admin")
    public List<String> orders() {
        return List.of("coffee", "milk");
    }

    @POST
    public String create(@NotBlank String item) {
        return item;
    }
}
