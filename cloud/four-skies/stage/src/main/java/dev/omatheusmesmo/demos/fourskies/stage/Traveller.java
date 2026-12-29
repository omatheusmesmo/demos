package dev.omatheusmesmo.demos.fourskies.stage;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import dev.omatheusmesmo.demos.fourskies.stage.Step.Outcome;
import jakarta.inject.Singleton;
import tools.jackson.databind.ObjectMapper;

/**
 * The client of the four applications. It has no cloud SDK and no credentials, only the signed requests it receives.
 */
@Singleton
public class Traveller {

    private static final Pattern ERROR_CODE = Pattern.compile("<Code>([^<]+)</Code>|\"code\"\\s*:\\s*\"([^\"]+)\"");
    private static final byte[] RECEIPT = "%PDF-1.4\n% one coffee, four skies\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Signed(String method, URI uri, Map<String, String> headers) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Opened(UUID id, Signed upload) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Received(UUID id, String mediaType, long size, Signed download) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Reviewed(String verdict, int attempt) {
    }

    private record Timed(HttpResponse<byte[]> response, long millis) {
    }

    private static final Duration REVIEW_PATIENCE = Duration.ofSeconds(30);
    private static final Duration REVIEW_PAUSE = Duration.ofMillis(100);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final ObjectMapper json;

    Traveller(ObjectMapper json) {
        this.json = json;
    }

    public void deliver(URI sky, Consumer<Step> steps) throws IOException, InterruptedException {
        Opened opened = open(sky, steps);
        Timed upload = send(opened.upload(), RECEIPT);
        steps.accept(step("upload without credentials", upload, isSuccess(upload)));
        Received received = received(sky, opened.id(), steps);
        Timed download = send(received.download(), null);
        steps.accept(step("download, same bytes", download,
                isSuccess(download) && Arrays.equals(download.response().body(), RECEIPT)));
        review(sky, opened.id(), 1, steps);
    }

    /**
     * Loses the worker right after it takes the job. The queue has to notice and deliver the job again.
     */
    public void crash(URI sky, Consumer<Step> steps) throws IOException, InterruptedException {
        Opened opened = open(sky, steps);
        Timed upload = send(opened.upload(), RECEIPT);
        steps.accept(step("upload without credentials", upload, isSuccess(upload)));
        Timed crash = exchange(HttpRequest.newBuilder(sky.resolve("/worker/crashes/1")).PUT(BodyPublishers.noBody()).build());
        requireSuccess(crash);
        steps.accept(step("the next worker will crash", crash, true));
        review(sky, opened.id(), 2, steps);
    }

    /**
     * Uses the upload permission of one receipt to write another.
     */
    public void hijack(URI sky, Consumer<Step> steps) throws IOException, InterruptedException {
        Opened mine = open(sky, steps);
        UUID victim = UUID.randomUUID();
        Signed forged = new Signed(mine.upload().method(),
                URI.create(mine.upload().uri().toString().replace(mine.id().toString(), victim.toString())),
                mine.upload().headers());
        steps.accept(attack("write someone else's receipt", send(forged, RECEIPT)));
    }

    /**
     * Uses the permission to upload a receipt to read it.
     */
    public void peek(URI sky, Consumer<Step> steps) throws IOException, InterruptedException {
        Opened opened = open(sky, steps);
        Timed upload = send(opened.upload(), RECEIPT);
        steps.accept(step("upload without credentials", upload, isSuccess(upload)));
        Signed forged = new Signed("GET", opened.upload().uri(), opened.upload().headers());
        steps.accept(attack("read with the upload URL", send(forged, null)));
    }

    private Opened open(URI sky, Consumer<Step> steps) throws IOException, InterruptedException {
        Timed response = exchange(HttpRequest.newBuilder(sky.resolve("/receipts"))
                .header("Content-Type", "application/json")
                .POST(BodyPublishers.ofString("{\"mediaType\":\"application/pdf\"}")).build());
        requireSuccess(response);
        steps.accept(step("ask for an upload URL", response, true));
        return json.readValue(response.response().body(), Opened.class);
    }

    private Received received(URI sky, UUID id, Consumer<Step> steps) throws IOException, InterruptedException {
        Timed response = exchange(HttpRequest.newBuilder(sky.resolve("/receipts/" + id)).build());
        requireSuccess(response);
        steps.accept(step("the domain sees the receipt", response, true));
        return json.readValue(response.response().body(), Received.class);
    }

    private void review(URI sky, UUID id, int attempts, Consumer<Step> steps) throws IOException, InterruptedException {
        Timed submission = exchange(HttpRequest.newBuilder(sky.resolve("/receipts/" + id + "/submission"))
                .POST(BodyPublishers.noBody()).build());
        requireSuccess(submission);
        steps.accept(step("queue the review", submission, true));

        long start = System.nanoTime();
        HttpRequest question = HttpRequest.newBuilder(sky.resolve("/receipts/" + id + "/review")).build();
        Timed answer = exchange(question);
        while (!isSuccess(answer) && System.nanoTime() - start < REVIEW_PATIENCE.toNanos()) {
            Thread.sleep(REVIEW_PAUSE);
            answer = exchange(question);
        }
        requireSuccess(answer);
        Reviewed reviewed = json.readValue(answer.response().body(), Reviewed.class);
        steps.accept(new Step("the review arrives",
                reviewed.verdict().equals("APPROVED") && reviewed.attempt() >= attempts ? Outcome.OK : Outcome.FAILED,
                "%s, attempt %d".formatted(reviewed.verdict().toLowerCase(Locale.ROOT), reviewed.attempt()),
                Duration.ofNanos(System.nanoTime() - start).toMillis()));
    }

    private Timed send(Signed request, byte[] content) throws IOException, InterruptedException {
        BodyPublisher body = content == null ? BodyPublishers.noBody() : BodyPublishers.ofByteArray(content);
        HttpRequest.Builder builder = HttpRequest.newBuilder(request.uri()).method(request.method(), body);
        request.headers().forEach(builder::header);
        return exchange(builder.build());
    }

    private Timed exchange(HttpRequest request) throws IOException, InterruptedException {
        long start = System.nanoTime();
        HttpResponse<byte[]> response = http.send(request, BodyHandlers.ofByteArray());
        return new Timed(response, Duration.ofNanos(System.nanoTime() - start).toMillis());
    }

    private static boolean isSuccess(Timed timed) {
        return timed.response().statusCode() / 100 == 2;
    }

    private static void requireSuccess(Timed timed) throws IOException {
        if (!isSuccess(timed)) {
            throw new IOException("The application answered " + describe(timed.response()));
        }
    }

    private static Step step(String name, Timed timed, boolean expected) {
        return new Step(name, expected ? Outcome.OK : Outcome.FAILED, describe(timed.response()), timed.millis());
    }

    private static Step attack(String name, Timed timed) {
        return new Step(name, isSuccess(timed) ? Outcome.BREACH : Outcome.REFUSED, describe(timed.response()),
                timed.millis());
    }

    private static String describe(HttpResponse<byte[]> response) {
        Matcher code = ERROR_CODE.matcher(new String(response.body(), StandardCharsets.UTF_8));
        if (response.statusCode() < 400 || !code.find()) {
            return String.valueOf(response.statusCode());
        }
        return response.statusCode() + " " + (code.group(1) != null ? code.group(1) : code.group(2));
    }
}
