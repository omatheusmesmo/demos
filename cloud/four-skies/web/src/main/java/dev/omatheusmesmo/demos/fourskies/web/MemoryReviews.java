package dev.omatheusmesmo.demos.fourskies.web;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptId;
import dev.omatheusmesmo.demos.fourskies.receipt.Review;
import dev.omatheusmesmo.demos.fourskies.receipt.Reviews;
import jakarta.inject.Singleton;

/**
 * An adapter can be a map until the application needs more: the domain does not know the difference.
 */
@Singleton
public class MemoryReviews implements Reviews {

    private final Map<ReceiptId, Review> reviews = new ConcurrentHashMap<>();

    @Override
    public void record(Review review) {
        reviews.putIfAbsent(review.receipt(), review);
    }

    @Override
    public Optional<Review> find(ReceiptId id) {
        return Optional.ofNullable(reviews.get(id));
    }
}
