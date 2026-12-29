package dev.omatheusmesmo.demos.fourskies.receipt;

import java.net.URI;
import java.time.Instant;
import java.util.Map;

/**
 * One HTTP request that a client without cloud credentials may send until it expires. The headers are part of the
 * permission: a cloud can refuse the request when one of them is missing.
 */
public record SignedRequest(String method, URI uri, Map<String, String> headers, Instant expiresAt) {

    public SignedRequest {
        headers = Map.copyOf(headers);
    }
}
