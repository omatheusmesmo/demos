package dev.omatheusmesmo.demos.fourskies.oci;

import com.oracle.bmc.queue.QueueClient;
import com.oracle.bmc.queue.requests.GetStatsRequest;
import dev.omatheusmesmo.demos.fourskies.contract.KnownGap;
import dev.omatheusmesmo.demos.fourskies.contract.ReceiptJobsContract;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;

/**
 * The test with many workers waits for <a href="https://github.com/floci-io/floci-oci/issues/268">floci-oci#268</a>. Run
 * it against another release with {@code make test-oci IMAGE=floci/floci-oci:nightly}, and remove the {@link KnownGap}
 * when it passes there every time.
 */
@QuarkusTest
@QuarkusTestResource(FlociOci.class)
@KnownGap(test = "manyWorkersLoseNoJob", intermittent = true, issue = "https://github.com/floci-io/floci-oci/issues/268", reason = "floci-oci changes the messages of a queue without a lock, so concurrent calls can fail and leave the queue unreadable")
class QueueReceiptJobsTest extends ReceiptJobsContract {

    @Inject
    QueueClient messages;

    @Inject
    QueueLocator queue;

    @Override
    protected long abandonedJobs() {
        return messages.getStats(GetStatsRequest.builder().queueId(queue.id()).build())
                .getQueueStats().getDlq().getVisibleMessages();
    }
}
