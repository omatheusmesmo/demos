package dev.omatheusmesmo.demos.fourskies.azure;

import com.azure.storage.queue.QueueServiceClient;
import com.azure.storage.queue.QueueServiceClientBuilder;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Quarkus has no extension for Storage Queues, so this is the client of the Azure SDK.
 */
@Singleton
public class QueueProducer {

    @Produces
    @Singleton
    QueueServiceClient queues(@ConfigProperty(name = "four-skies.storage.connection-string") String connection) {
        return new QueueServiceClientBuilder().connectionString(connection).buildClient();
    }
}
