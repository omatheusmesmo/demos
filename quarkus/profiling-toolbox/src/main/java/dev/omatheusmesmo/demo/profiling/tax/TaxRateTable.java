package dev.omatheusmesmo.demo.profiling.tax;

import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Lazy static tax rate lookup whose blocking class initializer pins a virtual thread on Java 25.
 */
public final class TaxRateTable {

    private static final Map<String, Double> RATES;

    static {
        try {
            TimeUnit.MILLISECONDS.sleep(20);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        RATES = Map.of(
                "BR", 0.15,
                "US", 0.08,
                "EU", 0.20);
    }

    private TaxRateTable() {
    }

    public static long computeTaxCents(String region, long amountCents) {
        double rate = RATES.getOrDefault(region, 0.10);
        return Math.round(amountCents * rate);
    }
}
