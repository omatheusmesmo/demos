package dev.omatheusmesmo.demos.fourskies.receipt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;

import dev.omatheusmesmo.demos.fourskies.receipt.Review.Verdict;
import org.junit.jupiter.api.Test;

class ReviewDeskTest {

    private static final byte[] PDF = "%PDF-1.4".getBytes(StandardCharsets.US_ASCII);

    private final MemoryStore store = new MemoryStore();
    private final MemoryJobs jobs = new MemoryJobs();
    private final MemoryReviews reviews = new MemoryReviews();
    private final Receipts receipts = new Receipts(store, jobs, reviews);
    private final ReviewDesk desk = new ReviewDesk(jobs, store, reviews, Duration.ofSeconds(1));
    private final ReceiptId id = ReceiptId.random();

    @Test
    void approvesAFileThatIsWhatItSays() {
        store.storeIfAbsent(id, new ReceiptFile(ReceiptFormat.PDF, PDF));
        receipts.submit(id);

        assertThat(desk.reviewNext()).isTrue();

        assertThat(receipts.review(id)).hasValue(new Review(id, Verdict.APPROVED, 1));
        assertThat(jobs.done).isEqualTo(1);
    }

    @Test
    void rejectsAFileThatPretendsToBeAnother() {
        store.storeIfAbsent(id, new ReceiptFile(ReceiptFormat.PNG, PDF));
        receipts.submit(id);

        desk.reviewNext();

        assertThat(receipts.review(id)).hasValue(new Review(id, Verdict.REJECTED, 1));
    }

    @Test
    void refusesToSubmitWithoutAFile() {
        assertThatThrownBy(() -> receipts.submit(id)).isInstanceOf(MissingReceiptException.class);
        assertThat(desk.reviewNext()).isFalse();
    }

    private static class MemoryStore implements ReceiptStore {

        private final Map<ReceiptId, ReceiptFile> files = new HashMap<>();

        @Override
        public SignedRequest allowUpload(ReceiptId id, ReceiptFormat format, Duration validity) {
            throw new UnsupportedOperationException();
        }

        @Override
        public SignedRequest allowDownload(ReceiptId id, Duration validity) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean storeIfAbsent(ReceiptId id, ReceiptFile file) {
            return files.putIfAbsent(id, file) == null;
        }

        @Override
        public Optional<ReceiptFile> find(ReceiptId id) {
            return Optional.ofNullable(files.get(id));
        }

        @Override
        public void delete(ReceiptId id) {
            files.remove(id);
        }
    }

    private static class MemoryJobs implements ReceiptJobs {

        private final Queue<ReceiptId> waiting = new ArrayDeque<>();
        private int done;

        @Override
        public void publish(ReceiptId id) {
            waiting.add(id);
        }

        @Override
        public Optional<ReceiptJob> take(Duration lease) {
            return Optional.ofNullable(waiting.poll()).map(Job::new);
        }

        private class Job implements ReceiptJob {

            private final ReceiptId receipt;

            Job(ReceiptId receipt) {
                this.receipt = receipt;
            }

            @Override
            public ReceiptId receipt() {
                return receipt;
            }

            @Override
            public int attempt() {
                return 1;
            }

            @Override
            public void done() {
                done++;
            }

            @Override
            public void giveBack() {
                waiting.add(receipt);
            }
        }
    }

    private static class MemoryReviews implements Reviews {

        private final Map<ReceiptId, Review> reviews = new HashMap<>();

        @Override
        public void record(Review review) {
            reviews.putIfAbsent(review.receipt(), review);
        }

        @Override
        public Optional<Review> find(ReceiptId id) {
            return Optional.ofNullable(reviews.get(id));
        }
    }
}
