package dev.omatheusmesmo.demos.fourskies.receipt;

import java.util.Optional;

public interface Reviews {

    /**
     * Keeps the first review of a receipt, because its job can be delivered again.
     */
    void record(Review review);

    Optional<Review> find(ReceiptId id);
}
