package dev.omatheusmesmo.demo.profiling.tax;

import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

/**
 * Tax calculation endpoint running on a virtual thread to surface class-initializer pinning in JFR.
 */
@Path("/api/v1/tax")
@Produces(MediaType.APPLICATION_JSON)
public class TaxResource {

    @GET
    @Path("/calculate")
    @RunOnVirtualThread
    public TaxQuoteResponse calculate(
            @QueryParam("region") @DefaultValue("BR") String region,
            @QueryParam("amountCents") @DefaultValue("10000") long amountCents) {
        if (amountCents < 0) {
            throw new BadRequestException("amountCents must be >= 0");
        }
        long taxCents = TaxRateTable.computeTaxCents(region, amountCents);
        Thread thread = Thread.currentThread();
        return new TaxQuoteResponse(region, amountCents, taxCents, thread.isVirtual(), thread.getName());
    }

    public record TaxQuoteResponse(String region, long amountCents, long taxCents, boolean virtualThread, String thread) {
    }
}
