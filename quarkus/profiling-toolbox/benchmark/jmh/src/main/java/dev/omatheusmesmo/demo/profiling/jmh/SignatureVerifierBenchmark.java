package dev.omatheusmesmo.demo.profiling.jmh;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.concurrent.TimeUnit;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

@State(Scope.Thread)
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.SECONDS)
@Fork(1)
@Warmup(iterations = 2, time = 1)
@Measurement(iterations = 3, time = 1)
public class SignatureVerifierBenchmark {

    @Param({"1000", "40000"})
    public int rounds;

    private MessageDigest threadLocalDigest;
    private byte[] seed;

    @Setup(Level.Trial)
    public void setup() throws NoSuchAlgorithmException {
        threadLocalDigest = MessageDigest.getInstance("SHA-256");
        seed = "order-1001".getBytes(StandardCharsets.UTF_8);
    }

    @Benchmark
    public String perCallDigest() throws NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] value = seed;
        for (int i = 0; i < rounds; i++) {
            value = digest.digest(value);
        }
        return HexFormat.of().formatHex(value);
    }

    @Benchmark
    public String reusedDigest() {
        byte[] value = seed;
        for (int i = 0; i < rounds; i++) {
            value = threadLocalDigest.digest(value);
        }
        return HexFormat.of().formatHex(value);
    }
}
