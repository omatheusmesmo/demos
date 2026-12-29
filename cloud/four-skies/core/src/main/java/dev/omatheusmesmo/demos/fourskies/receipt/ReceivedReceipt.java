package dev.omatheusmesmo.demos.fourskies.receipt;

public record ReceivedReceipt(ReceiptId id, ReceiptFormat format, long size, SignedRequest download) {
}
