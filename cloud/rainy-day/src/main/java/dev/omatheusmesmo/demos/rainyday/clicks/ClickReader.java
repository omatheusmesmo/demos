package dev.omatheusmesmo.demos.rainyday.clicks;

import java.util.ArrayList;
import java.util.List;

import software.amazon.awssdk.services.kinesis.KinesisClient;
import software.amazon.awssdk.services.kinesis.model.ExpiredIteratorException;
import software.amazon.awssdk.services.kinesis.model.GetRecordsResponse;
import software.amazon.awssdk.services.kinesis.model.GetShardIteratorRequest;
import software.amazon.awssdk.services.kinesis.model.Record;
import software.amazon.awssdk.services.kinesis.model.ShardIteratorType;

/**
 * Reads one shard in batches. When the iterator expires, the {@link Restart} decides where to read from.
 */
public class ClickReader {

    /**
     * Where a reader continues after it loses its iterator.
     */
    public enum Restart {
        LATEST,
        TRIM_HORIZON,
        AFTER_LAST_READ
    }

    private final KinesisClient kinesis;
    private final String stream;
    private final String shard;
    private final Restart restart;

    private String iterator;
    private String lastSequenceNumber;

    public ClickReader(KinesisClient kinesis, String stream, String shard, Restart restart) {
        this.kinesis = kinesis;
        this.stream = stream;
        this.shard = shard;
        this.restart = restart;
        this.iterator = iteratorAt(ShardIteratorType.TRIM_HORIZON);
    }

    /**
     * @throws ExpiredIteratorException when the iterator expired; the reader is already at its new position by then
     */
    public List<String> read(int limit) {
        GetRecordsResponse response;
        try {
            response = kinesis.getRecords(request -> request.shardIterator(iterator).limit(limit));
        } catch (ExpiredIteratorException e) {
            iterator = restartIterator();
            throw e;
        }
        iterator = response.nextShardIterator();
        List<String> clicks = new ArrayList<>();
        for (Record record : response.records()) {
            clicks.add(record.data().asUtf8String());
            lastSequenceNumber = record.sequenceNumber();
        }
        return clicks;
    }

    private String restartIterator() {
        return switch (restart) {
            case LATEST -> iteratorAt(ShardIteratorType.LATEST);
            case TRIM_HORIZON -> iteratorAt(ShardIteratorType.TRIM_HORIZON);
            case AFTER_LAST_READ -> lastSequenceNumber == null
                    ? iteratorAt(ShardIteratorType.TRIM_HORIZON)
                    : iteratorAfter(lastSequenceNumber);
        };
    }

    private String iteratorAt(ShardIteratorType type) {
        return kinesis.getShardIterator(position().shardIteratorType(type).build()).shardIterator();
    }

    private String iteratorAfter(String sequenceNumber) {
        return kinesis.getShardIterator(position()
                .shardIteratorType(ShardIteratorType.AFTER_SEQUENCE_NUMBER)
                .startingSequenceNumber(sequenceNumber)
                .build()).shardIterator();
    }

    private GetShardIteratorRequest.Builder position() {
        return GetShardIteratorRequest.builder().streamName(stream).shardId(shard);
    }
}
