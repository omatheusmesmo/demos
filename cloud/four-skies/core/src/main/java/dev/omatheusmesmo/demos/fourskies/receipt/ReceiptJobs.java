package dev.omatheusmesmo.demos.fourskies.receipt;

import java.time.Duration;
import java.util.Optional;

/**
 * The port to the queue of a cloud. A job is delivered at least once, so a receipt can be reviewed twice.
 * {@code ReceiptJobsContract} says what every adapter has to do.
 */
public interface ReceiptJobs {

    /**
     * A job that failed this many times is set aside. Pub/Sub accepts no smaller number.
     */
    int MAX_ATTEMPTS = 5;

    void publish(ReceiptId id);

    /**
     * Takes one job, which no other worker sees until the lease ends.
     */
    Optional<ReceiptJob> take(Duration lease);
}
