package dev.omatheusmesmo.demo.profiling.reports;

import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

/**
 * Account statement export endpoint exhibiting high short-lived allocation churn.
 */
@Path("/api/v1/reports")
@Produces(MediaType.APPLICATION_JSON)
public class ReportResource {

    private final StatementExportService exportService;

    @Inject
    public ReportResource(StatementExportService exportService) {
        this.exportService = exportService;
    }

    @GET
    @Path("/statement")
    public StatementExportResponse exportStatement(
            @QueryParam("accountId") @DefaultValue("acct-42") String accountId,
            @QueryParam("lines") @DefaultValue("4000") int lines) {
        if (lines < 1) {
            throw new BadRequestException("lines must be >= 1");
        }
        StatementExportService.StatementSummary summary = exportService.exportStatement(accountId, lines);
        return new StatementExportResponse(
                summary.accountId(),
                summary.lines(),
                summary.allocatedBytes(),
                summary.totalChars());
    }

    public record StatementExportResponse(String accountId, int lines, long allocatedBytes, int totalChars) {
    }
}
