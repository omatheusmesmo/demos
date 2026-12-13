package dev.omatheusmesmo.demo.profiling.audit;

import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

/**
 * Audit snapshot cache endpoint exhibiting unbounded heap retention.
 */
@Path("/api/v1/audit")
@Produces(MediaType.APPLICATION_JSON)
public class AuditResource {

    private final AuditCacheService cacheService;

    @Inject
    public AuditResource(AuditCacheService cacheService) {
        this.cacheService = cacheService;
    }

    @POST
    @Path("/snapshots")
    public AuditCacheService.AuditCacheStatus capture(
            @QueryParam("megabytes") @DefaultValue("1") int megabytes,
            @QueryParam("source") @DefaultValue("checkout") String source) {
        if (megabytes < 1) {
            throw new BadRequestException("megabytes must be >= 1");
        }
        return cacheService.retain(megabytes, source);
    }

    @GET
    @Path("/snapshots")
    public AuditCacheService.AuditCacheStatus status() {
        return cacheService.status();
    }

    @DELETE
    @Path("/snapshots")
    public AuditCacheService.AuditCacheStatus clear() {
        return cacheService.clear();
    }
}
