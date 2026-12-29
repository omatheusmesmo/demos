package dev.omatheusmesmo.demos.fourskies.contract;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptId;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptJob;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptJobs;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * What every cloud has to do for a job, with the least that the four promise: at least one delivery, in any order.
 */
@ExtendWith(KnownGapExtension.class)
public abstract class ReceiptJobsContract {

    private static final Duration LONG = Duration.ofSeconds(60);
    private static final Duration SHORT = Duration.ofSeconds(2);

    private final ReceiptId id = ReceiptId.random();

    @Inject
    protected ReceiptJobs jobs;

    /**
     * Asks the cloud, not the adapter, how many jobs were set aside so far.
     */
    protected abstract long abandonedJobs();

    @Test
    void aPublishedJobIsTaken() {
        jobs.publish(id);

        ReceiptJob job = await(id, LONG, Duration.ofSeconds(5));

        assertThat(job.attempt()).isEqualTo(1);
        job.done();
    }

    @Test
    void aTakenJobIsHiddenUntilItsLeaseEnds() throws Exception {
        jobs.publish(id);
        await(id, SHORT.plusSeconds(2), Duration.ofSeconds(5));

        assertThat(find(id, LONG, Duration.ofSeconds(1))).isEmpty();
        ReceiptJob again = await(id, LONG, Duration.ofSeconds(10));

        assertThat(again.attempt()).isEqualTo(2);
        again.done();
    }

    @Test
    void aFinishedJobDoesNotComeBack() throws Exception {
        jobs.publish(id);
        await(id, SHORT, Duration.ofSeconds(5)).done();

        assertThat(find(id, LONG, SHORT.plusSeconds(3))).isEmpty();
    }

    @Test
    void aJobGivenBackDoesNotWaitForItsLease() {
        jobs.publish(id);
        await(id, LONG, Duration.ofSeconds(5)).giveBack();

        ReceiptJob again = await(id, LONG, Duration.ofSeconds(5));

        assertThat(again.attempt()).isEqualTo(2);
        again.done();
    }

    @Test
    void aJobThatKeepsFailingIsSetAside() {
        long before = abandonedJobs();
        jobs.publish(id);
        for (int attempt = 1; attempt <= ReceiptJobs.MAX_ATTEMPTS; attempt++) {
            ReceiptJob job = await(id, LONG, Duration.ofSeconds(5));
            assertThat(job.attempt()).isEqualTo(attempt);
            job.giveBack();
        }

        assertThat(find(id, LONG, Duration.ofSeconds(3))).isEmpty();
        assertThat(abandonedJobs()).isEqualTo(before + 1);
    }

    @Test
    void aLateWorkerBreaksNothing() {
        jobs.publish(id);
        ReceiptJob late = await(id, Duration.ofSeconds(1), Duration.ofSeconds(5));
        ReceiptJob current = await(id, LONG, Duration.ofSeconds(10));

        late.giveBack();
        late.done();
        current.done();
    }

    @Test
    void manyWorkersLoseNoJob() throws Exception {
        Set<ReceiptId> published = ConcurrentHashMap.newKeySet();
        Set<ReceiptId> finished = ConcurrentHashMap.newKeySet();
        for (int i = 0; i < 40; i++) {
            ReceiptId receipt = ReceiptId.random();
            published.add(receipt);
            jobs.publish(receipt);
        }

        Instant end = Instant.now().plusSeconds(20);
        List<Future<?>> workers = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            for (int i = 0; i < 8; i++) {
                workers.add(executor.submit(() -> {
                    while (!finished.containsAll(published) && Instant.now().isBefore(end)) {
                        jobs.take(LONG).ifPresent(job -> {
                            finished.add(job.receipt());
                            job.done();
                        });
                    }
                }));
            }
        }

        for (Future<?> worker : workers) {
            worker.get();
        }
        assertThat(finished).containsAll(published);
    }

    @Test
    void anEmptyQueueAnswersSoon() {
        Instant start = Instant.now();
        Optional<ReceiptJob> job = jobs.take(LONG);
        while (job.isPresent()) {
            job.get().done();
            start = Instant.now();
            job = jobs.take(LONG);
        }

        assertThat(Duration.between(start, Instant.now())).isLessThan(Duration.ofSeconds(5));
    }

    private ReceiptJob await(ReceiptId receipt, Duration lease, Duration patience) {
        return find(receipt, lease, patience)
                .orElseThrow(() -> new AssertionError("The job did not arrive in " + patience.toSeconds() + " s"));
    }

    /**
     * Finishes the jobs that other tests left behind.
     */
    private Optional<ReceiptJob> find(ReceiptId receipt, Duration lease, Duration patience) {
        Instant end = Instant.now().plus(patience);
        while (Instant.now().isBefore(end)) {
            Optional<ReceiptJob> job = jobs.take(lease);
            if (job.isPresent() && job.get().receipt().equals(receipt)) {
                return job;
            }
            job.ifPresent(ReceiptJob::done);
        }
        return Optional.empty();
    }
}
