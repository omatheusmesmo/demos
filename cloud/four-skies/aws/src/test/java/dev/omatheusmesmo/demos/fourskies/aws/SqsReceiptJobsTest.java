package dev.omatheusmesmo.demos.fourskies.aws;

import dev.omatheusmesmo.demos.fourskies.contract.ReceiptJobsContract;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.QueueAttributeName;

@QuarkusTest
@QuarkusTestResource(FlociAws.class)
class SqsReceiptJobsTest extends ReceiptJobsContract {

    @Inject
    SqsClient sqs;

    @ConfigProperty(name = "four-skies.abandoned-queue")
    String abandoned;

    @Override
    protected long abandonedJobs() {
        String url = sqs.getQueueUrl(get -> get.queueName(abandoned)).queueUrl();
        return Long.parseLong(sqs.getQueueAttributes(get -> get.queueUrl(url)
                .attributeNames(QueueAttributeName.APPROXIMATE_NUMBER_OF_MESSAGES))
                .attributes().get(QueueAttributeName.APPROXIMATE_NUMBER_OF_MESSAGES));
    }
}
