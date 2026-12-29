package dev.omatheusmesmo.demos.fourskies.azure;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;

import com.azure.core.util.Context;
import com.azure.storage.queue.QueueClient;
import com.azure.storage.queue.QueueServiceClient;
import com.azure.storage.queue.models.QueueErrorCode;
import com.azure.storage.queue.models.QueueMessageItem;
import com.azure.storage.queue.models.QueueStorageException;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptId;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptJob;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptJobs;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class StorageQueueReceiptJobs implements ReceiptJobs {

    private static final Set<QueueErrorCode> LEASE_ENDED = Set.of(QueueErrorCode.MESSAGE_NOT_FOUND,
            QueueErrorCode.POP_RECEIPT_MISMATCH);

    private final QueueClient queue;
    private final QueueClient abandoned;

    StorageQueueReceiptJobs(QueueServiceClient queues, @ConfigProperty(name = "four-skies.queue") String queue,
            @ConfigProperty(name = "four-skies.abandoned-queue") String abandoned) {
        this.queue = queues.getQueueClient(queue);
        this.abandoned = queues.getQueueClient(abandoned);
    }

    @Override
    public void publish(ReceiptId id) {
        queue.sendMessage(id.toString());
    }

    /**
     * Storage Queues count the deliveries but set nothing aside, so the job that failed too often moves here.
     */
    @Override
    public Optional<ReceiptJob> take(Duration lease) {
        while (true) {
            Optional<QueueMessageItem> message = queue.receiveMessages(1, lease, null, Context.NONE).stream().findFirst();
            if (message.isEmpty() || message.get().getDequeueCount() <= MAX_ATTEMPTS) {
                return message.map(StorageQueueJob::new);
            }
            abandoned.sendMessage(message.get().getBody());
            new StorageQueueJob(message.get()).done();
        }
    }

    private class StorageQueueJob implements ReceiptJob {

        private final QueueMessageItem message;

        StorageQueueJob(QueueMessageItem message) {
            this.message = message;
        }

        @Override
        public ReceiptId receipt() {
            return ReceiptId.parse(message.getBody().toString());
        }

        @Override
        public int attempt() {
            return (int) message.getDequeueCount();
        }

        @Override
        public void done() {
            ifStillMine(() -> queue.deleteMessage(message.getMessageId(), message.getPopReceipt()));
        }

        @Override
        public void giveBack() {
            ifStillMine(() -> queue.updateMessage(message.getMessageId(), message.getPopReceipt(),
                    message.getBody().toString(), Duration.ZERO));
        }

        private void ifStillMine(Runnable action) {
            try {
                action.run();
            } catch (QueueStorageException e) {
                if (!LEASE_ENDED.contains(e.getErrorCode())) {
                    throw e;
                }
            }
        }
    }
}
