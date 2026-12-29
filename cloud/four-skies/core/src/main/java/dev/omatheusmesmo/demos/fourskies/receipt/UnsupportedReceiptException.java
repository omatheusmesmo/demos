package dev.omatheusmesmo.demos.fourskies.receipt;

public class UnsupportedReceiptException extends RuntimeException {

    public UnsupportedReceiptException(String mediaType) {
        super("A receipt is a PDF, PNG or JPEG file, not " + mediaType);
    }
}
