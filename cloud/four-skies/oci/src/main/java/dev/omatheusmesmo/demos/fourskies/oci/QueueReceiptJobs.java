package dev.omatheusmesmo.demos.fourskies.oci;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import com.oracle.bmc.model.BmcException;
import com.oracle.bmc.queue.QueueClient;
import com.oracle.bmc.queue.model.GetMessage;
import com.oracle.bmc.queue.model.PutMessagesDetails;
import com.oracle.bmc.queue.model.PutMessagesDetailsEntry;
import com.oracle.bmc.queue.model.UpdateMessageDetails;
import com.oracle.bmc.queue.requests.DeleteMessageRequest;
import com.oracle.bmc.queue.requests.GetMessagesRequest;
import com.oracle.bmc.queue.requests.PutMessagesRequest;
import com.oracle.bmc.queue.requests.UpdateMessageRequest;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptId;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptJob;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptJobs;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class QueueReceiptJobs implements ReceiptJobs {

    private static final int NOT_FOUND = 404;
    private static final int CONFLICT = 409;

    private final QueueClient messages;
    private final QueueLocator queue;

    QueueReceiptJobs(QueueClient messages, QueueLocator queue) {
        this.messages = messages;
        this.queue = queue;
    }

    @Override
    public void publish(ReceiptId id) {
        messages.putMessages(PutMessagesRequest.builder()
                .queueId(queue.id())
                .putMessagesDetails(PutMessagesDetails.builder()
                        .messages(List.of(PutMessagesDetailsEntry.builder().content(id.toString()).build()))
                        .build())
                .build());
    }

    @Override
    public Optional<ReceiptJob> take(Duration lease) {
        return messages.getMessages(GetMessagesRequest.builder()
                .queueId(queue.id())
                .limit(1)
                .timeoutInSeconds(1)
                .visibilityInSeconds((int) lease.toSeconds())
                .build())
                .getGetMessages().getMessages().stream().findFirst().map(QueueJob::new);
    }

    private class QueueJob implements ReceiptJob {

        private final GetMessage message;

        QueueJob(GetMessage message) {
            this.message = message;
        }

        @Override
        public ReceiptId receipt() {
            return ReceiptId.parse(message.getContent());
        }

        @Override
        public int attempt() {
            return message.getDeliveryCount();
        }

        @Override
        public void done() {
            ifStillMine(() -> messages.deleteMessage(DeleteMessageRequest.builder()
                    .queueId(queue.id()).messageReceipt(message.getReceipt()).build()));
        }

        @Override
        public void giveBack() {
            ifStillMine(() -> messages.updateMessage(UpdateMessageRequest.builder()
                    .queueId(queue.id()).messageReceipt(message.getReceipt())
                    .updateMessageDetails(UpdateMessageDetails.builder().visibilityInSeconds(0).build())
                    .build()));
        }

        private void ifStillMine(Runnable action) {
            try {
                action.run();
            } catch (BmcException e) {
                if (e.getStatusCode() != NOT_FOUND && e.getStatusCode() != CONFLICT) {
                    throw e;
                }
            }
        }
    }
}
