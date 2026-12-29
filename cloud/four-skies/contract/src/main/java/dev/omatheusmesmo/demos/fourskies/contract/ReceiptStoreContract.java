package dev.omatheusmesmo.demos.fourskies.contract;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptFile;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptFormat;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptId;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptStore;
import dev.omatheusmesmo.demos.fourskies.receipt.SignedRequest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * What every cloud has to do for a receipt. The signed requests are sent with a plain HTTP client, as a browser would.
 */
@ExtendWith(KnownGapExtension.class)
public abstract class ReceiptStoreContract {

    private static final Duration LONG = Duration.ofMinutes(10);
    private static final Duration SHORT = Duration.ofSeconds(3);

    private final HttpClient http = HttpClient.newHttpClient();
    private final ReceiptId id = ReceiptId.random();

    @Inject
    protected ReceiptStore store;

    /**
     * The error codes this cloud documents for a signed request that is expired, or used for something else. A refusal
     * for another reason would prove nothing.
     */
    protected abstract Set<String> refusals();

    @Test
    void anUploadedFileComesBackByteForByte() throws Exception {
        byte[] content = bytes(3 * 1024 * 1024);

        HttpResponse<byte[]> upload = send(store.allowUpload(id, ReceiptFormat.PDF, LONG), content);

        assertThat(upload.statusCode()).as(body(upload)).isBetween(200, 299);
        assertThat(store.find(id)).hasValueSatisfying(file -> {
            assertThat(file.content()).isEqualTo(content);
            assertThat(file.format()).isEqualTo(ReceiptFormat.PDF);
        });
    }

    @Test
    void aStoredFileCanBeDownloadedWithoutCredentials() throws Exception {
        byte[] content = bytes(1024);
        store.storeIfAbsent(id, new ReceiptFile(ReceiptFormat.PNG, content));

        HttpResponse<byte[]> download = send(store.allowDownload(id, LONG), null);

        assertThat(download.statusCode()).as(body(download)).isEqualTo(200);
        assertThat(download.body()).isEqualTo(content);
        assertThat(download.headers().firstValue("content-type")).hasValue("image/png");
    }

    @Test
    void anExpiredUploadIsRefused() throws Exception {
        SignedRequest upload = store.allowUpload(id, ReceiptFormat.PDF, SHORT);

        Thread.sleep(SHORT.plusSeconds(2));

        assertRefused(send(upload, bytes(16)));
        assertThat(store.find(id)).isEmpty();
    }

    @Test
    void anExpiredDownloadIsRefused() throws Exception {
        store.storeIfAbsent(id, new ReceiptFile(ReceiptFormat.PDF, bytes(16)));
        SignedRequest download = store.allowDownload(id, SHORT);

        Thread.sleep(SHORT.plusSeconds(2));

        assertRefused(send(download, null));
    }

    @Test
    void anUploadPermissionIsOnlyForItsReceipt() throws Exception {
        ReceiptId other = ReceiptId.random();

        assertRefused(send(redirected(store.allowUpload(id, ReceiptFormat.PDF, LONG), other), bytes(16)));
        assertThat(store.find(other)).isEmpty();
    }

    @Test
    void aDownloadPermissionIsOnlyForItsReceipt() throws Exception {
        ReceiptId other = ReceiptId.random();
        store.storeIfAbsent(id, new ReceiptFile(ReceiptFormat.PDF, bytes(16)));
        store.storeIfAbsent(other, new ReceiptFile(ReceiptFormat.PDF, bytes(16)));

        assertRefused(send(redirected(store.allowDownload(id, LONG), other), null));
    }

    @Test
    void anUploadPermissionCannotRead() throws Exception {
        SignedRequest upload = store.allowUpload(id, ReceiptFormat.PDF, LONG);
        send(upload, bytes(16));

        assertRefused(send(new SignedRequest("GET", upload.uri(), upload.headers(), upload.expiresAt()), null));
    }

    @Test
    void aDownloadPermissionCannotWrite() throws Exception {
        byte[] content = bytes(16);
        store.storeIfAbsent(id, new ReceiptFile(ReceiptFormat.PDF, content));
        SignedRequest download = store.allowDownload(id, LONG);

        assertRefused(send(new SignedRequest("PUT", download.uri(), store.allowUpload(id, ReceiptFormat.PDF, LONG).headers(),
                download.expiresAt()), bytes(32)));
        assertThat(store.find(id)).hasValueSatisfying(file -> assertThat(file.content()).isEqualTo(content));
    }

    @Test
    void aStoredFileIsNotReplaced() {
        byte[] first = bytes(16);

        assertThat(store.storeIfAbsent(id, new ReceiptFile(ReceiptFormat.PDF, first))).isTrue();
        assertThat(store.storeIfAbsent(id, new ReceiptFile(ReceiptFormat.PNG, bytes(32)))).isFalse();
        assertThat(store.find(id)).hasValueSatisfying(file -> assertThat(file.content()).isEqualTo(first));
    }

    @Test
    void oneOfManyConcurrentWritersWins() throws Exception {
        int writers = 16;
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(writers)) {
            for (int i = 0; i < writers; i++) {
                ReceiptFile file = new ReceiptFile(ReceiptFormat.PDF, bytes(64 * 1024 + i));
                Callable<Boolean> write = () -> {
                    start.await();
                    return store.storeIfAbsent(id, file);
                };
                results.add(executor.submit(write));
            }
            start.countDown();
        }

        int winner = -1;
        for (int i = 0; i < writers; i++) {
            if (results.get(i).get()) {
                assertThat(winner).as("a second writer also won").isEqualTo(-1);
                winner = i;
            }
        }
        assertThat(winner).as("no writer won").isNotEqualTo(-1);
        int size = 64 * 1024 + winner;
        assertThat(store.find(id)).hasValueSatisfying(file -> assertThat(file.content()).hasSize(size));
    }

    @Test
    void aReceiptWithoutFileIsEmpty() {
        assertThat(store.find(id)).isEmpty();
    }

    @Test
    void aDeletedFileIsGoneAndCanBeDeletedAgain() {
        store.storeIfAbsent(id, new ReceiptFile(ReceiptFormat.PDF, bytes(16)));

        store.delete(id);
        store.delete(id);

        assertThat(store.find(id)).isEmpty();
    }

    private SignedRequest redirected(SignedRequest request, ReceiptId other) {
        String uri = request.uri().toString();
        assertThat(uri).contains(id.toString());
        return new SignedRequest(request.method(), URI.create(uri.replace(id.toString(), other.toString())),
                request.headers(), request.expiresAt());
    }

    private HttpResponse<byte[]> send(SignedRequest request, byte[] content) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(request.uri())
                .method(request.method(), content == null ? BodyPublishers.noBody() : BodyPublishers.ofByteArray(content));
        request.headers().forEach(builder::header);
        return http.send(builder.build(), BodyHandlers.ofByteArray());
    }

    private void assertRefused(HttpResponse<byte[]> response) {
        assertThat(response.statusCode()).as(body(response)).isBetween(400, 499);
        assertThat(refusals()).as(body(response)).anyMatch(body(response)::contains);
    }

    private static String body(HttpResponse<byte[]> response) {
        return new String(response.body(), 0, Math.min(response.body().length, 500));
    }

    private static byte[] bytes(int size) {
        byte[] bytes = new byte[size];
        new Random().nextBytes(bytes);
        return bytes;
    }
}
