package dev.omatheusmesmo.demo.profiling.payments;

import jakarta.enterprise.context.ApplicationScoped;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Verifies webhook signatures with uncached iterative SHA-256 key derivation,
 * creating a clear CPU plateau in flamegraphs and JFR ExecutionSample profiles.
 */
@ApplicationScoped
public class SignatureVerifier {

    public String verify(String payload, int rounds) {
        if (rounds < 1) {
            throw new IllegalArgumentException("rounds must be at least 1");
        }
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            byte[] value = payload.getBytes(StandardCharsets.UTF_8);
            for (int i = 0; i < rounds; i++) {
                value = sha256.digest(value);
            }
            return HexFormat.of().formatHex(value);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is mandatory on every JVM", e);
        }
    }
}
