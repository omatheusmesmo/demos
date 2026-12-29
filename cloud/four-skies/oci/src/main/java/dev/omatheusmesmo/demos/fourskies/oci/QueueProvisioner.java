package dev.omatheusmesmo.demos.fourskies.oci;

import java.time.Duration;
import java.time.Instant;

import com.oracle.bmc.queue.QueueAdminClient;
import com.oracle.bmc.queue.model.CreateQueueDetails;
import com.oracle.bmc.queue.requests.CreateQueueRequest;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptJobs;
import dev.omatheusmesmo.demos.fourskies.web.Provisioner;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@Singleton
public class QueueProvisioner implements Provisioner {

    private static final Duration PATIENCE = Duration.ofSeconds(30);

    private final QueueAdminClient queues;
    private final QueueLocator queue;
    private final String name;
    private final String compartment;

    QueueProvisioner(QueueAdminClient queues, QueueLocator queue, @ConfigProperty(name = "four-skies.queue") String name,
            @ConfigProperty(name = "quarkus.oracle-cloud.auth.api-key.tenant-id") String compartment) {
        this.queues = queues;
        this.queue = queue;
        this.name = name;
        this.compartment = compartment;
    }

    /**
     * The creation is a work request, so the queue exists only some time after the answer.
     */
    @Override
    public void provision() {
        if (queue.find().isPresent()) {
            return;
        }
        queues.createQueue(CreateQueueRequest.builder()
                .createQueueDetails(CreateQueueDetails.builder()
                        .displayName(name)
                        .compartmentId(compartment)
                        .deadLetterQueueDeliveryCount(ReceiptJobs.MAX_ATTEMPTS)
                        .build())
                .build());
        Instant end = Instant.now().plus(PATIENCE);
        while (queue.find().isEmpty() && Instant.now().isBefore(end)) {
            pause();
        }
    }

    private static void pause() {
        try {
            Thread.sleep(Duration.ofMillis(200));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
