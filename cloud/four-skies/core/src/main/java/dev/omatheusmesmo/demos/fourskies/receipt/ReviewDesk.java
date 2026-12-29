package dev.omatheusmesmo.demos.fourskies.receipt;

import java.time.Duration;
import java.util.Optional;

import dev.omatheusmesmo.demos.fourskies.receipt.Review.Verdict;

public class ReviewDesk {

    private final ReceiptJobs jobs;
    private final ReceiptStore store;
    private final Reviews reviews;
    private final Duration lease;

    public ReviewDesk(ReceiptJobs jobs, ReceiptStore store, Reviews reviews, Duration lease) {
        this.jobs = jobs;
        this.store = store;
        this.reviews = reviews;
        this.lease = lease;
    }

    /**
     * @return {@code false} when there was nothing to review
     */
    public boolean reviewNext() {
        Optional<ReceiptJob> next = jobs.take(lease);
        next.ifPresent(job -> {
            reviews.record(new Review(job.receipt(), verdict(job.receipt()), job.attempt()));
            job.done();
        });
        return next.isPresent();
    }

    private Verdict verdict(ReceiptId id) {
        return store.find(id)
                .filter(file -> file.format().matches(file.content()))
                .map(file -> Verdict.APPROVED)
                .orElse(Verdict.REJECTED);
    }
}
