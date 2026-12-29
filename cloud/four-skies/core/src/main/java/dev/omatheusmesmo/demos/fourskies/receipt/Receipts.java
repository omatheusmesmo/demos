package dev.omatheusmesmo.demos.fourskies.receipt;

import java.time.Duration;
import java.util.Optional;

public class Receipts {

    static final Duration UPLOAD_VALIDITY = Duration.ofMinutes(15);
    static final Duration DOWNLOAD_VALIDITY = Duration.ofMinutes(5);

    private final ReceiptStore store;
    private final ReceiptJobs jobs;
    private final Reviews reviews;

    public Receipts(ReceiptStore store, ReceiptJobs jobs, Reviews reviews) {
        this.store = store;
        this.jobs = jobs;
        this.reviews = reviews;
    }

    public OpenedReceipt open(String mediaType) {
        ReceiptId id = ReceiptId.random();
        return new OpenedReceipt(id, store.allowUpload(id, ReceiptFormat.of(mediaType), UPLOAD_VALIDITY));
    }

    public Optional<ReceivedReceipt> received(ReceiptId id) {
        return store.find(id).map(file -> new ReceivedReceipt(id, file.format(), file.content().length,
                store.allowDownload(id, DOWNLOAD_VALIDITY)));
    }

    public void submit(ReceiptId id) {
        if (store.find(id).isEmpty()) {
            throw new MissingReceiptException(id);
        }
        jobs.publish(id);
    }

    public Optional<Review> review(ReceiptId id) {
        return reviews.find(id);
    }
}
