package dev.omatheusmesmo.demos.fourskies.receipt;

import java.util.Objects;

public record ReceiptFile(ReceiptFormat format, byte[] content) {

    public ReceiptFile {
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(content, "content");
    }
}
