package dev.omatheusmesmo.demos.rainyday.orders;

import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;

import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.Message;

@ApplicationScoped
public class OrderQueue {

    private static final int WAIT_SECONDS = 3;

    private final SqsClient sqs;

    public OrderQueue(SqsClient sqs) {
        this.sqs = sqs;
    }

    public void send(String queueUrl, Order order) {
        sqs.sendMessage(request -> request.queueUrl(queueUrl).messageBody(order.toMessage()));
    }

    /**
     * Receives at most one message, and deletes it only after the handler returns.
     *
     * @return whether a message arrived
     */
    public boolean handleNext(String queueUrl, OrderHandler handler) {
        List<Message> messages = sqs.receiveMessage(request -> request.queueUrl(queueUrl)
                .maxNumberOfMessages(1)
                .waitTimeSeconds(WAIT_SECONDS)).messages();
        for (Message message : messages) {
            handler.handle(Order.fromMessage(message.body()));
            sqs.deleteMessage(request -> request.queueUrl(queueUrl).receiptHandle(message.receiptHandle()));
        }
        return !messages.isEmpty();
    }
}
