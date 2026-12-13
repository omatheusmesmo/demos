package dev.omatheusmesmo.demo.profiling.payments;

import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

/**
 * Payment webhook verification endpoint exhibiting CPU-bound signature hashing.
 */
@Path("/api/v1/payments")
@Produces(MediaType.APPLICATION_JSON)
public class PaymentWebhookResource {

    private final SignatureVerifier verifier;

    @Inject
    public PaymentWebhookResource(SignatureVerifier verifier) {
        this.verifier = verifier;
    }

    @GET
    @Path("/verify-signature")
    public SignatureVerificationResponse verifySignature(
            @QueryParam("payload") @DefaultValue("order-1001") String payload,
            @QueryParam("rounds") @DefaultValue("40000") int rounds) {
        if (rounds < 1) {
            throw new BadRequestException("rounds must be >= 1");
        }
        String signature = verifier.verify(payload, rounds);
        return new SignatureVerificationResponse(payload, rounds, signature, true);
    }

    public record SignatureVerificationResponse(String payload, int rounds, String signature, boolean valid) {
    }
}
