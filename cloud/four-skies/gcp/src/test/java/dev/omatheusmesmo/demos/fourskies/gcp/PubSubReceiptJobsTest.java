package dev.omatheusmesmo.demos.fourskies.gcp;

import java.time.Duration;
import java.util.List;

import com.google.api.gax.grpc.GrpcCallContext;
import com.google.api.gax.rpc.DeadlineExceededException;
import com.google.cloud.pubsub.v1.SubscriptionAdminClient;
import com.google.pubsub.v1.PullRequest;
import com.google.pubsub.v1.ReceivedMessage;
import com.google.pubsub.v1.SubscriptionName;
import dev.omatheusmesmo.demos.fourskies.contract.ReceiptJobsContract;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@QuarkusTest
@QuarkusTestResource(FlociGcp.class)
class PubSubReceiptJobsTest extends ReceiptJobsContract {

    private static long seen;

    @Inject
    SubscriptionAdminClient subscriptions;

    @ConfigProperty(name = "quarkus.google.cloud.project-id")
    String project;

    @ConfigProperty(name = "four-skies.abandoned-queue")
    String abandoned;

    /**
     * Pub/Sub has no call that counts messages, so this takes them and keeps the sum.
     */
    @Override
    protected long abandonedJobs() {
        SubscriptionName subscription = SubscriptionName.of(project, abandoned);
        List<String> messages;
        do {
            messages = pull(subscription);
            if (!messages.isEmpty()) {
                subscriptions.acknowledge(subscription, messages);
            }
            seen += messages.size();
        } while (!messages.isEmpty());
        return seen;
    }

    private List<String> pull(SubscriptionName subscription) {
        try {
            return subscriptions.pullCallable()
                    .call(PullRequest.newBuilder().setSubscription(subscription.toString()).setMaxMessages(10).build(),
                            GrpcCallContext.createDefault().withTimeoutDuration(Duration.ofSeconds(2)))
                    .getReceivedMessagesList().stream().map(ReceivedMessage::getAckId).toList();
        } catch (DeadlineExceededException e) {
            return List.of();
        }
    }
}
