package dev.omatheusmesmo.demos.fourskies.receipt;

import java.util.Arrays;
import java.util.HexFormat;

public enum ReceiptFormat {
    PDF("application/pdf", "25504446"),
    PNG("image/png", "89504e470d0a1a0a"),
    JPEG("image/jpeg", "ffd8ff");

    private final String mediaType;
    private final byte[] signature;

    ReceiptFormat(String mediaType, String signature) {
        this.mediaType = mediaType;
        this.signature = HexFormat.of().parseHex(signature);
    }

    public String mediaType() {
        return mediaType;
    }

    /**
     * @return whether the content starts as a file of this format does, whatever its media type says
     */
    public boolean matches(byte[] content) {
        return content.length >= signature.length
                && Arrays.equals(content, 0, signature.length, signature, 0, signature.length);
    }

    public static ReceiptFormat of(String mediaType) {
        return Arrays.stream(values())
                .filter(format -> format.mediaType.equals(mediaType))
                .findFirst()
                .orElseThrow(() -> new UnsupportedReceiptException(mediaType));
    }
}
