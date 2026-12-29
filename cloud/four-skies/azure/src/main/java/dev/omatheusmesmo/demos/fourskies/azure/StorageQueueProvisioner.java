package dev.omatheusmesmo.demos.fourskies.azure;

import com.azure.storage.queue.QueueServiceClient;
import dev.omatheusmesmo.demos.fourskies.web.Provisioner;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@Singleton
public class StorageQueueProvisioner implements Provisioner {

    private final QueueServiceClient queues;
    private final String queue;
    private final String abandoned;

    StorageQueueProvisioner(QueueServiceClient queues, @ConfigProperty(name = "four-skies.queue") String queue,
            @ConfigProperty(name = "four-skies.abandoned-queue") String abandoned) {
        this.queues = queues;
        this.queue = queue;
        this.abandoned = abandoned;
    }

    @Override
    public void provision() {
        queues.getQueueClient(queue).createIfNotExists();
        queues.getQueueClient(abandoned).createIfNotExists();
    }
}
