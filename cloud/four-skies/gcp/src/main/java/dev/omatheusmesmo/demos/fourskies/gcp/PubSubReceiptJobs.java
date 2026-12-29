package dev.omatheusmesmo.demos.fourskies.gcp;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import com.google.api.gax.grpc.GrpcCallContext;
import com.google.api.gax.rpc.DeadlineExceededException;
import com.google.cloud.pubsub.v1.SubscriptionAdminClient;
import com.google.cloud.pubsub.v1.TopicAdminClient;
import com.google.protobuf.ByteString;
import com.google.pubsub.v1.PubsubMessage;
import com.google.pubsub.v1.PullRequest;
import com.google.pubsub.v1.ReceivedMessage;
import com.google.pubsub.v1.SubscriptionName;
import com.google.pubsub.v1.TopicName;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptId;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptJob;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptJobs;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Pub/Sub has no queue: a topic with one subscription does the work of one. The subscription has the lease of all its
 * messages, so each message gets its own right after the pull.
 */
@ApplicationScoped
public class PubSubReceiptJobs implements ReceiptJobs {

    private static final Duration PATIENCE = Duration.ofSeconds(1);

    private final TopicAdminClient topics;
    private final SubscriptionAdminClient subscriptions;
    private final TopicName topic;
    private final SubscriptionName subscription;

    PubSubReceiptJobs(TopicAdminClient topics, SubscriptionAdminClient subscriptions,
            @ConfigProperty(name = "quarkus.google.cloud.project-id") String project,
            @ConfigProperty(name = "four-skies.queue") String queue) {
        this.topics = topics;
        this.subscriptions = subscriptions;
        this.topic = TopicName.of(project, queue);
        this.subscription = SubscriptionName.of(project, queue);
    }

    @Override
    public void publish(ReceiptId id) {
        topics.publish(topic, List.of(PubsubMessage.newBuilder().setData(ByteString.copyFromUtf8(id.toString())).build()));
    }

    @Override
    public Optional<ReceiptJob> take(Duration lease) {
        PullRequest request = PullRequest.newBuilder().setSubscription(subscription.toString()).setMaxMessages(1).build();
        try {
            return subscriptions.pullCallable()
                    .call(request, GrpcCallContext.createDefault().withTimeoutDuration(PATIENCE))
                    .getReceivedMessagesList().stream().findFirst()
                    .map(message -> new PubSubJob(message, lease));
        } catch (DeadlineExceededException e) {
            return Optional.empty();
        }
    }

    private class PubSubJob implements ReceiptJob {

        private final ReceivedMessage message;

        PubSubJob(ReceivedMessage message, Duration lease) {
            this.message = message;
            leaseFor(lease);
        }

        @Override
        public ReceiptId receipt() {
            return ReceiptId.parse(message.getMessage().getData().toStringUtf8());
        }

        @Override
        public int attempt() {
            return message.getDeliveryAttempt();
        }

        @Override
        public void done() {
            subscriptions.acknowledge(subscription, List.of(message.getAckId()));
        }

        @Override
        public void giveBack() {
            leaseFor(Duration.ZERO);
        }

        private void leaseFor(Duration lease) {
            subscriptions.modifyAckDeadline(subscription, List.of(message.getAckId()), (int) lease.toSeconds());
        }
    }
}
