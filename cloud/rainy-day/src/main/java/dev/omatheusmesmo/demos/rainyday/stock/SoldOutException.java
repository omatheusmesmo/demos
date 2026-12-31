package dev.omatheusmesmo.demos.rainyday.stock;

public class SoldOutException extends RuntimeException {

    public SoldOutException(String product, Throwable cause) {
        super("No %s left".formatted(product), cause);
    }

    public SoldOutException(String product) {
        this(product, null);
    }
}
