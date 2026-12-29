package dev.omatheusmesmo.demos.fourskies.receipt;

public record Review(ReceiptId receipt, Verdict verdict, int attempt) {

    public enum Verdict {
        APPROVED,
        REJECTED
    }
}
