package dev.omatheusmesmo.demos.fourskies.gcp;

import com.google.api.gax.rpc.AlreadyExistsException;
import com.google.cloud.pubsub.v1.SubscriptionAdminClient;
import com.google.cloud.pubsub.v1.TopicAdminClient;
import com.google.pubsub.v1.DeadLetterPolicy;
import com.google.pubsub.v1.Subscription;
import com.google.pubsub.v1.SubscriptionName;
import com.google.pubsub.v1.TopicName;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptJobs;
import dev.omatheusmesmo.demos.fourskies.web.Provisioner;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@Singleton
public class PubSubProvisioner implements Provisioner {

    private final TopicAdminClient topics;
    private final SubscriptionAdminClient subscriptions;
    private final String project;
    private final String queue;
    private final String abandoned;

    PubSubProvisioner(TopicAdminClient topics, SubscriptionAdminClient subscriptions,
            @ConfigProperty(name = "quarkus.google.cloud.project-id") String project,
            @ConfigProperty(name = "four-skies.queue") String queue,
            @ConfigProperty(name = "four-skies.abandoned-queue") String abandoned) {
        this.topics = topics;
        this.subscriptions = subscriptions;
        this.project = project;
        this.queue = queue;
        this.abandoned = abandoned;
    }

    @Override
    public void provision() {
        create(subscription(abandoned));
        create(subscription(queue).setDeadLetterPolicy(DeadLetterPolicy.newBuilder()
                .setDeadLetterTopic(TopicName.of(project, abandoned).toString())
                .setMaxDeliveryAttempts(ReceiptJobs.MAX_ATTEMPTS)));
    }

    private Subscription.Builder subscription(String name) {
        return Subscription.newBuilder()
                .setName(SubscriptionName.of(project, name).toString())
                .setTopic(TopicName.of(project, name).toString());
    }

    private void create(Subscription.Builder subscription) {
        ignoringExisting(() -> topics.createTopic(TopicName.parse(subscription.getTopic())));
        ignoringExisting(() -> subscriptions.createSubscription(subscription.build()));
    }

    private static void ignoringExisting(Runnable creation) {
        try {
            creation.run();
        } catch (AlreadyExistsException e) {
            return;
        }
    }
}
