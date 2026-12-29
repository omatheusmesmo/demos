package dev.omatheusmesmo.demos.fourskies.web;

import java.time.Duration;

import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptJobs;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptStore;
import dev.omatheusmesmo.demos.fourskies.receipt.Receipts;
import dev.omatheusmesmo.demos.fourskies.receipt.ReviewDesk;
import dev.omatheusmesmo.demos.fourskies.receipt.Reviews;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@Singleton
public class ReceiptsProducer {

    @Produces
    @Singleton
    Receipts receipts(ReceiptStore store, ReceiptJobs jobs, Reviews reviews) {
        return new Receipts(store, jobs, reviews);
    }

    @Produces
    @Singleton
    ReviewDesk desk(ReceiptJobs jobs, ReceiptStore store, Reviews reviews,
            @ConfigProperty(name = "four-skies.worker.lease", defaultValue = "PT30S") Duration lease) {
        return new ReviewDesk(jobs, store, reviews, lease);
    }
}
