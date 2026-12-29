package dev.omatheusmesmo.demos.fourskies.web;

import java.util.UUID;

import dev.omatheusmesmo.demos.fourskies.receipt.MissingReceiptException;
import dev.omatheusmesmo.demos.fourskies.receipt.OpenedReceipt;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptId;
import dev.omatheusmesmo.demos.fourskies.receipt.Receipts;
import dev.omatheusmesmo.demos.fourskies.receipt.Review.Verdict;
import dev.omatheusmesmo.demos.fourskies.receipt.SignedRequest;
import dev.omatheusmesmo.demos.fourskies.receipt.UnsupportedReceiptException;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.reactive.ResponseStatus;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

@Path("/receipts")
public class ReceiptResource {

    public record NewReceipt(String mediaType) {
    }

    public record Opened(UUID id, SignedRequest upload) {
    }

    public record Received(UUID id, String mediaType, long size, SignedRequest download) {
    }

    public record Reviewed(UUID id, Verdict verdict, int attempt) {
    }

    public record Problem(String message) {
    }

    private final Receipts receipts;

    ReceiptResource(Receipts receipts) {
        this.receipts = receipts;
    }

    @POST
    @ResponseStatus(201)
    public Opened open(NewReceipt receipt) {
        OpenedReceipt opened = receipts.open(receipt.mediaType());
        return new Opened(opened.id().value(), opened.upload());
    }

    @GET
    @Path("/{id}")
    public Received received(UUID id) {
        return receipts.received(new ReceiptId(id))
                .map(receipt -> new Received(id, receipt.format().mediaType(), receipt.size(), receipt.download()))
                .orElseThrow(NotFoundException::new);
    }

    @POST
    @Path("/{id}/submission")
    @ResponseStatus(202)
    public void submit(UUID id) {
        receipts.submit(new ReceiptId(id));
    }

    @GET
    @Path("/{id}/review")
    public Reviewed review(UUID id) {
        return receipts.review(new ReceiptId(id))
                .map(review -> new Reviewed(id, review.verdict(), review.attempt()))
                .orElseThrow(NotFoundException::new);
    }

    @ServerExceptionMapper
    Response missing(MissingReceiptException exception) {
        return Response.status(Response.Status.CONFLICT).entity(new Problem(exception.getMessage())).build();
    }

    @ServerExceptionMapper
    Response unsupported(UnsupportedReceiptException exception) {
        return Response.status(Response.Status.UNSUPPORTED_MEDIA_TYPE).entity(new Problem(exception.getMessage())).build();
    }
}
