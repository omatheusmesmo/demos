package dev.omatheusmesmo.demos.fourskies.aws;

import java.time.Duration;
import java.util.Optional;

import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptId;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptJob;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptJobs;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.MessageNotInflightException;
import software.amazon.awssdk.services.sqs.model.MessageSystemAttributeName;
import software.amazon.awssdk.services.sqs.model.ReceiptHandleIsInvalidException;

@ApplicationScoped
public class SqsReceiptJobs implements ReceiptJobs {

    private final SqsClient sqs;
    private final String queue;

    SqsReceiptJobs(SqsClient sqs, @ConfigProperty(name = "four-skies.queue") String queue) {
        this.sqs = sqs;
        this.queue = queue;
    }

    @Override
    public void publish(ReceiptId id) {
        sqs.sendMessage(send -> send.queueUrl(url()).messageBody(id.toString()));
    }

    @Override
    public Optional<ReceiptJob> take(Duration lease) {
        return sqs.receiveMessage(receive -> receive.queueUrl(url())
                .maxNumberOfMessages(1)
                .waitTimeSeconds(1)
                .visibilityTimeout((int) lease.toSeconds())
                .messageSystemAttributeNames(MessageSystemAttributeName.APPROXIMATE_RECEIVE_COUNT))
                .messages().stream().findFirst().map(SqsJob::new);
    }

    private String url() {
        return sqs.getQueueUrl(get -> get.queueName(queue)).queueUrl();
    }

    private class SqsJob implements ReceiptJob {

        private final Message message;

        SqsJob(Message message) {
            this.message = message;
        }

        @Override
        public ReceiptId receipt() {
            return ReceiptId.parse(message.body());
        }

        @Override
        public int attempt() {
            return Integer.parseInt(message.attributes().get(MessageSystemAttributeName.APPROXIMATE_RECEIVE_COUNT));
        }

        @Override
        public void done() {
            ifStillMine(() -> sqs.deleteMessage(delete -> delete.queueUrl(url()).receiptHandle(message.receiptHandle())));
        }

        @Override
        public void giveBack() {
            ifStillMine(() -> sqs.changeMessageVisibility(change -> change.queueUrl(url())
                    .receiptHandle(message.receiptHandle()).visibilityTimeout(0)));
        }

        private void ifStillMine(Runnable action) {
            try {
                action.run();
            } catch (MessageNotInflightException | ReceiptHandleIsInvalidException e) {
                return;
            }
        }
    }
}
