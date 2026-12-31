package dev.omatheusmesmo.demos.rainyday.clicks;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import jakarta.inject.Inject;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dev.omatheusmesmo.demos.rainyday.Aws;
import dev.omatheusmesmo.demos.rainyday.Aws.Stream;
import dev.omatheusmesmo.demos.rainyday.Faults;
import dev.omatheusmesmo.demos.rainyday.Faults.Fault;
import dev.omatheusmesmo.demos.rainyday.clicks.ClickReader.Restart;
import io.quarkus.test.junit.QuarkusTest;
import software.amazon.awssdk.services.kinesis.KinesisClient;
import software.amazon.awssdk.services.kinesis.model.ExpiredIteratorException;

/**
 * Ten clicks are in the stream. The iterator expires after the reader took the first four.
 */
@QuarkusTest
class ClickReaderTest {

    private static final List<String> CLICKS = IntStream.range(0, 10).mapToObj(Integer::toString).toList();

    @Inject
    Aws aws;

    @Inject
    Faults faults;

    @Inject
    KinesisClient kinesis;

    private Stream stream;

    @BeforeEach
    void publishClicks() {
        stream = aws.stream();
        aws.publish(stream, CLICKS);
    }

    @Test
    void latestSkipsWhatWasNotRead() {
        assertThat(readAroundAnExpiredIterator(Restart.LATEST)).containsExactlyElementsOf(CLICKS.subList(0, 4));
    }

    @Test
    void trimHorizonReadsEverythingAgain() {
        List<String> expected = new ArrayList<>(CLICKS.subList(0, 4));
        expected.addAll(CLICKS);

        assertThat(readAroundAnExpiredIterator(Restart.TRIM_HORIZON)).containsExactlyElementsOf(expected);
    }

    @Test
    void theLastSequenceNumberContinuesWhereItStopped() {
        assertThat(readAroundAnExpiredIterator(Restart.AFTER_LAST_READ)).containsExactlyElementsOf(CLICKS);
    }

    private List<String> readAroundAnExpiredIterator(Restart restart) {
        ClickReader reader = new ClickReader(kinesis, stream.name(), stream.shard(), restart);
        List<String> read = new ArrayList<>(reader.read(4));
        try (Fault _ = faults.expireIterators(stream.arn())) {
            assertThatExceptionOfType(ExpiredIteratorException.class).isThrownBy(() -> reader.read(10));
        }
        read.addAll(reader.read(10));
        return read;
    }
}
