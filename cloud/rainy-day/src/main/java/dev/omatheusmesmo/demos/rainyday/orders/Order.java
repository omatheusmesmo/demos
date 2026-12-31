package dev.omatheusmesmo.demos.rainyday.orders;

public record Order(String id, String product) {

    String toMessage() {
        return id + ":" + product;
    }

    static Order fromMessage(String body) {
        String[] parts = body.split(":", 2);
        return new Order(parts[0], parts[1]);
    }
}
