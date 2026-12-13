package dev.omatheusmesmo.demo.profiling.inventory;

import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

/**
 * Inventory reservation endpoint exhibiting coarse-grained monitor contention.
 */
@Path("/api/v1/inventory")
@Produces(MediaType.APPLICATION_JSON)
public class InventoryResource {

    private final InventoryLedgerService ledgerService;

    @Inject
    public InventoryResource(InventoryLedgerService ledgerService) {
        this.ledgerService = ledgerService;
    }

    @GET
    @Path("/reserve")
    public ReservationResponse reserve(
            @QueryParam("sku") @DefaultValue("SKU-100") String sku,
            @QueryParam("quantity") @DefaultValue("1") int quantity,
            @QueryParam("holdMillis") @DefaultValue("5") long holdMillis) {
        if (quantity < 1 || holdMillis < 0) {
            throw new BadRequestException("quantity must be >= 1 and holdMillis must be >= 0");
        }
        InventoryLedgerService.ReservationRecord record = ledgerService.reserve(sku, quantity, holdMillis);
        return new ReservationResponse(
                record.sku(),
                record.quantity(),
                record.waitNanos(),
                record.holdNanos(),
                record.thread());
    }

    public record ReservationResponse(String sku, int quantity, long waitNanos, long holdNanos, String thread) {
    }
}
