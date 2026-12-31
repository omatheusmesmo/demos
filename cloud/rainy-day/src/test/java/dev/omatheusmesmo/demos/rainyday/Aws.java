package dev.omatheusmesmo.demos.rainyday;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;

import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.BillingMode;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.ResourceInUseException;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;
import software.amazon.awssdk.services.kinesis.KinesisClient;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.QueueAttributeName;

/**
 * Creates the resources that a test needs, each one with a name of its own.
 */
@ApplicationScoped
public class Aws {

    private final DynamoDbClient dynamoDb;
    private final SqsClient sqs;
    private final KinesisClient kinesis;

    public Aws(DynamoDbClient dynamoDb, SqsClient sqs, KinesisClient kinesis) {
        this.dynamoDb = dynamoDb;
        this.sqs = sqs;
        this.kinesis = kinesis;
    }

    public void table(String name, String key) {
        try {
            dynamoDb.createTable(request -> request.tableName(name)
                    .keySchema(schema -> schema.attributeName(key).keyType(KeyType.HASH))
                    .attributeDefinitions(attribute -> attribute.attributeName(key).attributeType(ScalarAttributeType.S))
                    .billingMode(BillingMode.PAY_PER_REQUEST));
            dynamoDb.waiter().waitUntilTableExists(request -> request.tableName(name));
        } catch (ResourceInUseException _) {
            return;
        }
    }

    public Queues queues(Duration visibility, int maxReceives) {
        String name = "orders-" + UUID.randomUUID();
        String deadLetters = sqs.createQueue(request -> request.queueName(name + "-dead")).queueUrl();
        String deadLettersArn = sqs.getQueueAttributes(request -> request.queueUrl(deadLetters)
                .attributeNames(QueueAttributeName.QUEUE_ARN)).attributes().get(QueueAttributeName.QUEUE_ARN);
        String orders = sqs.createQueue(request -> request.queueName(name).attributes(Map.of(
                QueueAttributeName.VISIBILITY_TIMEOUT, Long.toString(visibility.toSeconds()),
                QueueAttributeName.REDRIVE_POLICY, """
                        {"deadLetterTargetArn": "%s", "maxReceiveCount": %d}""".formatted(deadLettersArn, maxReceives))))
                .queueUrl();
        return new Queues(orders, deadLetters);
    }

    public Stream stream() {
        String name = "clicks-" + UUID.randomUUID();
        kinesis.createStream(request -> request.streamName(name).shardCount(1));
        kinesis.waiter().waitUntilStreamExists(request -> request.streamName(name));
        String arn = kinesis.describeStreamSummary(request -> request.streamName(name))
                .streamDescriptionSummary().streamARN();
        String shard = kinesis.listShards(request -> request.streamName(name)).shards().getFirst().shardId();
        return new Stream(name, arn, shard);
    }

    public void publish(Stream stream, List<String> clicks) {
        for (String click : clicks) {
            kinesis.putRecord(request -> request.streamName(stream.name())
                    .partitionKey("visitor")
                    .data(SdkBytes.fromUtf8String(click)));
        }
    }

    public record Queues(String orders, String deadLetters) {
    }

    public record Stream(String name, String arn, String shard) {
    }
}
