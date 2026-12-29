package dev.omatheusmesmo.demos.fourskies.stage;

public record Step(String name, Outcome outcome, String detail, long millis) {

    public enum Outcome {
        OK,
        REFUSED,
        BREACH,
        FAILED
    }
}
