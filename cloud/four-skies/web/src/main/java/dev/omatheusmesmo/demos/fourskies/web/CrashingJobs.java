package dev.omatheusmesmo.demos.fourskies.web;

import java.time.Duration;
import java.util.Optional;

import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptId;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptJob;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptJobs;
import jakarta.annotation.Priority;
import jakarta.decorator.Decorator;
import jakarta.decorator.Delegate;
import jakarta.enterprise.inject.Any;

/**
 * Loses the worker right after it took a job. Neither the domain nor the adapter of the cloud knows about it.
 */
@Decorator
@Priority(1)
public class CrashingJobs implements ReceiptJobs {

    private final ReceiptJobs jobs;
    private final Crashes crashes;

    CrashingJobs(@Any @Delegate ReceiptJobs jobs, Crashes crashes) {
        this.jobs = jobs;
        this.crashes = crashes;
    }

    @Override
    public void publish(ReceiptId id) {
        jobs.publish(id);
    }

    @Override
    public Optional<ReceiptJob> take(Duration lease) {
        Optional<ReceiptJob> job = jobs.take(lease);
        if (job.isPresent() && crashes.next()) {
            throw new IllegalStateException("the worker crashed with the receipt " + job.get().receipt());
        }
        return job;
    }
}
