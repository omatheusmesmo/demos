package dev.omatheusmesmo.demos.fourskies.oci;

import java.util.Optional;

import com.oracle.bmc.queue.QueueAdminClient;
import com.oracle.bmc.queue.model.Queue.LifecycleState;
import com.oracle.bmc.queue.model.QueueSummary;
import com.oracle.bmc.queue.requests.ListQueuesRequest;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * The calls on an OCI queue need its OCID, which exists only after the creation.
 */
@ApplicationScoped
public class QueueLocator {

    private final QueueAdminClient queues;
    private final String name;
    private final String compartment;
    private volatile String id;

    QueueLocator(QueueAdminClient queues, @ConfigProperty(name = "four-skies.queue") String name,
            @ConfigProperty(name = "quarkus.oracle-cloud.auth.api-key.tenant-id") String compartment) {
        this.queues = queues;
        this.name = name;
        this.compartment = compartment;
    }

    public String id() {
        if (id == null) {
            id = find().orElseThrow(() -> new IllegalStateException("There is no active queue named " + name));
        }
        return id;
    }

    Optional<String> find() {
        return queues.listQueues(ListQueuesRequest.builder()
                .compartmentId(compartment).displayName(name).lifecycleState(LifecycleState.Active).build())
                .getQueueCollection().getItems().stream().map(QueueSummary::getId).findFirst();
    }
}
