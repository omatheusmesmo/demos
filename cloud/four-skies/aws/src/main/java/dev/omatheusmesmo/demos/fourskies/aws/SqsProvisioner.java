package dev.omatheusmesmo.demos.fourskies.aws;

import java.util.Map;

import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptJobs;
import dev.omatheusmesmo.demos.fourskies.web.Provisioner;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.QueueAttributeName;

@Singleton
public class SqsProvisioner implements Provisioner {

    private final SqsClient sqs;
    private final String queue;
    private final String abandoned;

    SqsProvisioner(SqsClient sqs, @ConfigProperty(name = "four-skies.queue") String queue,
            @ConfigProperty(name = "four-skies.abandoned-queue") String abandoned) {
        this.sqs = sqs;
        this.queue = queue;
        this.abandoned = abandoned;
    }

    @Override
    public void provision() {
        String abandonedUrl = sqs.createQueue(create -> create.queueName(abandoned)).queueUrl();
        String abandonedArn = sqs.getQueueAttributes(get -> get.queueUrl(abandonedUrl)
                .attributeNames(QueueAttributeName.QUEUE_ARN)).attributes().get(QueueAttributeName.QUEUE_ARN);
        sqs.createQueue(create -> create.queueName(queue).attributes(Map.of(QueueAttributeName.REDRIVE_POLICY,
                """
                        {"deadLetterTargetArn": "%s", "maxReceiveCount": "%d"}"""
                        .formatted(abandonedArn, ReceiptJobs.MAX_ATTEMPTS))));
    }
}
