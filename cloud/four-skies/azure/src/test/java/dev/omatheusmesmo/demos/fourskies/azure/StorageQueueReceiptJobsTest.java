package dev.omatheusmesmo.demos.fourskies.azure;

import com.azure.storage.queue.QueueServiceClient;
import dev.omatheusmesmo.demos.fourskies.contract.ReceiptJobsContract;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@QuarkusTest
@QuarkusTestResource(FlociAzure.class)
class StorageQueueReceiptJobsTest extends ReceiptJobsContract {

    @Inject
    QueueServiceClient queues;

    @ConfigProperty(name = "four-skies.abandoned-queue")
    String abandoned;

    @Override
    protected long abandonedJobs() {
        return queues.getQueueClient(abandoned).getProperties().getApproximateMessagesCountLong();
    }
}
