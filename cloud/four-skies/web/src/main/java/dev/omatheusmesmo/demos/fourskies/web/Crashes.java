package dev.omatheusmesmo.demos.fourskies.web;

import java.util.concurrent.atomic.AtomicInteger;

import jakarta.inject.Singleton;

/**
 * How many of the next jobs the worker drops, as if its process had died.
 */
@Singleton
public class Crashes {

    private final AtomicInteger planned = new AtomicInteger();

    public void plan(int crashes) {
        planned.set(crashes);
    }

    boolean next() {
        return planned.getAndUpdate(left -> Math.max(0, left - 1)) > 0;
    }
}
