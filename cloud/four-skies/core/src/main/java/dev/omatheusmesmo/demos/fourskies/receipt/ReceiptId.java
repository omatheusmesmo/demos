package dev.omatheusmesmo.demos.fourskies.receipt;

import java.util.Objects;
import java.util.UUID;

public record ReceiptId(UUID value) {

    public ReceiptId {
        Objects.requireNonNull(value, "value");
    }

    public static ReceiptId parse(String value) {
        return new ReceiptId(UUID.fromString(value));
    }

    public static ReceiptId random() {
        return new ReceiptId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
