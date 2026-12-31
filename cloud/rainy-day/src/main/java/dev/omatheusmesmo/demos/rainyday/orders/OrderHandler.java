package dev.omatheusmesmo.demos.rainyday.orders;

@FunctionalInterface
public interface OrderHandler {

    void handle(Order order);
}
