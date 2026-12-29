package dev.omatheusmesmo.demos.fourskies.receipt;

public class MissingReceiptException extends RuntimeException {

    public MissingReceiptException(ReceiptId id) {
        super("The receipt " + id + " has no file yet");
    }
}
