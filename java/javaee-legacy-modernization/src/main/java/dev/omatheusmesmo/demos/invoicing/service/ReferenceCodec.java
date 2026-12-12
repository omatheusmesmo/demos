package dev.omatheusmesmo.demos.invoicing.service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class ReferenceCodec {

    private ReferenceCodec() {
    }

    public static String encode(Long invoiceId, String customerCode) {
        String plain = "INV-" + invoiceId + "-" + customerCode;
        return Base64.getEncoder().encodeToString(plain.getBytes(StandardCharsets.UTF_8));
    }

    public static String decode(String reference) {
        return new String(Base64.getDecoder().decode(reference), StandardCharsets.UTF_8);
    }
}
