package dev.omatheusmesmo.demos.rainyday.retries;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import jakarta.inject.Inject;

import org.jboss.logging.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dev.omatheusmesmo.demos.rainyday.Aws;
import dev.omatheusmesmo.demos.rainyday.Aws.Stream;
import dev.omatheusmesmo.demos.rainyday.Faults;
import dev.omatheusmesmo.demos.rainyday.Faults.Fault;
import io.quarkiverse.amazon.common.AmazonClient;
import io.quarkus.test.junit.QuarkusTest;
import software.amazon.awssdk.awscore.AwsClient;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.kinesis.KinesisClient;
import software.amazon.awssdk.services.kinesis.model.ProvisionedThroughputExceededException;

/**
 * The same faults seen through three retry settings. Retries lower the number of errors and raise the time of a call.
 */
@QuarkusTest
class RetriesTest {

    private static final Logger LOG = Logger.getLogger(RetriesTest.class);
    private static final int WORKERS = 20;
    private static final int CALLS_PER_WORKER = 12;
    private static final int FAULTS_PERCENTAGE = 30;

    @Inject
    Aws aws;

    @Inject
    Faults faults;

    @Inject
    @AmazonClient("one-try")
    KinesisClient oneTry;

    @Inject
    KinesisClient sdkDefault;

    @Inject
    @AmazonClient("old-default")
    KinesisClient oldDefault;

    @Inject
    DynamoDbClient dynamoDb;

    private Stream stream;

    @BeforeEach
    void createStream() {
        stream = aws.stream();
    }

    @Test
    void attemptsOfEachClient() {
        assertThat(attemptsOf(oneTry)).isEqualTo(1);
        assertThat(attemptsOf(sdkDefault)).isEqualTo(3);
        assertThat(attemptsOf(oldDefault)).isEqualTo(4);
        assertThat(attemptsOf(dynamoDb)).isEqualTo(4);
    }

    @Test
    void healthyStreamHasNoErrors() throws Exception {
        assertThat(measure("no faults", oneTry).failures()).isZero();
    }

    @Test
    void retriesTradeErrorsForTime() throws Exception {
        try (Fault _ = faults.throttle(stream.arn(), FAULTS_PERCENTAGE)) {
            Figures withoutRetries = measure("one try", oneTry);
            Figures withRetries = measure("SDK default", sdkDefault);
            Figures withOldRetries = measure("old SDK default", oldDefault);

            assertThat(withRetries.failures()).isLessThan(withoutRetries.failures());
            assertThat(withOldRetries.failures()).isLessThan(withoutRetries.failures());
            assertThat(withRetries.percentile(95)).isGreaterThan(withoutRetries.percentile(95));
        }
    }

    private static int attemptsOf(AwsClient client) {
        return client.serviceClientConfiguration().overrideConfiguration().retryStrategy().orElseThrow().maxAttempts();
    }

    private Figures measure(String name, KinesisClient client) throws Exception {
        List<Call> calls = new ArrayList<>();
        try (ExecutorService workers = Executors.newFixedThreadPool(WORKERS)) {
            List<Future<List<Call>>> results = new ArrayList<>();
            for (int worker = 0; worker < WORKERS; worker++) {
                results.add(workers.submit(() -> callInSequence(client)));
            }
            for (Future<List<Call>> result : results) {
                calls.addAll(result.get());
            }
        }
        Figures figures = new Figures(calls);
        LOG.info("%-16s %d calls, %.1f%% failed, median %d ms, p95 %d ms, max %d ms".formatted(name, calls.size(),
                100.0 * figures.failures() / calls.size(), figures.percentile(50).toMillis(),
                figures.percentile(95).toMillis(), figures.percentile(100).toMillis()));
        return figures;
    }

    private List<Call> callInSequence(KinesisClient client) {
        List<Call> calls = new ArrayList<>();
        for (int call = 0; call < CALLS_PER_WORKER; call++) {
            long start = System.nanoTime();
            boolean failed = false;
            try {
                client.putRecord(request -> request.streamName(stream.name())
                        .partitionKey("visitor")
                        .data(SdkBytes.fromUtf8String("click")));
            } catch (ProvisionedThroughputExceededException _) {
                failed = true;
            }
            calls.add(new Call(failed, Duration.ofNanos(System.nanoTime() - start)));
        }
        return calls;
    }

    private record Call(boolean failed, Duration time) {
    }

    private record Figures(List<Call> calls) {

        long failures() {
            return calls.stream().filter(Call::failed).count();
        }

        Duration percentile(int percentile) {
            List<Duration> times = calls.stream().map(Call::time).sorted().toList();
            return times.get(Math.max(0, Math.ceilDiv(times.size() * percentile, 100) - 1));
        }
    }
}
