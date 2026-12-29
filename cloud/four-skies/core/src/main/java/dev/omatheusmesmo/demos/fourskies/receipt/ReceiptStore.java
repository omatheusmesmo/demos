package dev.omatheusmesmo.demos.fourskies.receipt;

import java.time.Duration;
import java.util.Optional;

/**
 * The port to the object storage of a cloud. {@code ReceiptStoreContract} says what every adapter has to do.
 */
public interface ReceiptStore {

    SignedRequest allowUpload(ReceiptId id, ReceiptFormat format, Duration validity);

    SignedRequest allowDownload(ReceiptId id, Duration validity);

    /**
     * @return {@code false}, without changing the stored file, when the receipt already has one
     */
    boolean storeIfAbsent(ReceiptId id, ReceiptFile file);

    Optional<ReceiptFile> find(ReceiptId id);

    /**
     * Does nothing when there is no file.
     */
    void delete(ReceiptId id);
}
