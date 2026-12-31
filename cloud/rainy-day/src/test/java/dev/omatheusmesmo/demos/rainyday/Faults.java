package dev.omatheusmesmo.demos.rainyday;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import jakarta.enterprise.context.ApplicationScoped;

import software.amazon.awssdk.services.fis.FisClient;
import software.amazon.awssdk.services.fis.model.CreateExperimentTemplateActionInput;
import software.amazon.awssdk.services.fis.model.CreateExperimentTemplateStopConditionInput;
import software.amazon.awssdk.services.fis.model.CreateExperimentTemplateTargetInput;
import software.amazon.awssdk.services.fis.model.ExperimentStatus;

/**
 * Breaks a Kinesis stream on purpose with AWS FIS experiments. Closing the {@link Fault} repairs it.
 */
@ApplicationScoped
public class Faults {

    private static final String ROLE = "arn:aws:iam::000000000000:role/fault-injection";
    private static final Duration PATIENCE = Duration.ofSeconds(10);

    private final FisClient fis;

    public Faults(FisClient fis) {
        this.fis = fis;
    }

    public Fault throttle(String streamArn, int percentage) {
        return start("aws:kinesis:stream-provisioned-throughput-exception", streamArn, percentage);
    }

    public Fault expireIterators(String streamArn) {
        return start("aws:kinesis:stream-expired-iterator-exception", streamArn, 100);
    }

    private Fault start(String action, String streamArn, int percentage) {
        String template = fis.createExperimentTemplate(request -> request
                .clientToken(UUID.randomUUID().toString())
                .description(action)
                .roleArn(ROLE)
                .stopConditions(CreateExperimentTemplateStopConditionInput.builder().source("none").build())
                .targets(Map.of("stream", CreateExperimentTemplateTargetInput.builder()
                        .resourceType("aws:kinesis:stream")
                        .resourceArns(streamArn)
                        .selectionMode("ALL")
                        .build()))
                .actions(Map.of("break-it", CreateExperimentTemplateActionInput.builder()
                        .actionId(action)
                        .parameters(Map.of("percentage", Integer.toString(percentage), "duration", "PT5M"))
                        .targets(Map.of("KinesisStreams", "stream"))
                        .build())))
                .experimentTemplate().id();
        String experiment = fis.startExperiment(request -> request
                .clientToken(UUID.randomUUID().toString())
                .experimentTemplateId(template)).experiment().id();
        await(() -> statusOf(experiment) == ExperimentStatus.RUNNING);
        return () -> {
            fis.stopExperiment(request -> request.id(experiment));
            await(() -> statusOf(experiment) == ExperimentStatus.STOPPED);
        };
    }

    private ExperimentStatus statusOf(String experiment) {
        return fis.getExperiment(request -> request.id(experiment)).experiment().state().status();
    }

    private static void await(BooleanSupplier condition) {
        long deadline = System.nanoTime() + PATIENCE.toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                throw new IllegalStateException("The experiment did not reach the expected state");
            }
            Thread.onSpinWait();
        }
    }

    @FunctionalInterface
    public interface Fault extends AutoCloseable {

        @Override
        void close();
    }
}
