package dev.omatheusmesmo.demos.fourskies.contract;

import java.util.Arrays;
import java.util.Optional;

import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ExtensionContext.Namespace;
import org.junit.jupiter.api.extension.TestExecutionExceptionHandler;

public class KnownGapExtension implements ExecutionCondition, TestExecutionExceptionHandler, AfterTestExecutionCallback {

    private static final Namespace NAMESPACE = Namespace.create(KnownGapExtension.class);

    @Override
    public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
        return context.getTestMethod().flatMap(method -> gap(context))
                .filter(gap -> gap.intermittent() && System.getProperty("floci.image", "").isBlank())
                .map(gap -> ConditionEvaluationResult.disabled(gap.reason()))
                .orElse(ConditionEvaluationResult.enabled("No intermittent gap"));
    }

    @Override
    public void handleTestExecutionException(ExtensionContext context, Throwable failure) throws Throwable {
        if (deterministicGap(context).isEmpty() || !(failure instanceof AssertionError)) {
            throw failure;
        }
        context.getStore(NAMESPACE).put("still-open", true);
    }

    @Override
    public void afterTestExecution(ExtensionContext context) {
        Optional<KnownGap> gap = deterministicGap(context);
        if (gap.isPresent() && context.getExecutionException().isEmpty()
                && context.getStore(NAMESPACE).get("still-open") == null) {
            throw new AssertionError("The emulator now passes this test, remove its @KnownGap: " + gap.get().issue());
        }
    }

    private static Optional<KnownGap> deterministicGap(ExtensionContext context) {
        return gap(context).filter(gap -> !gap.intermittent());
    }

    private static Optional<KnownGap> gap(ExtensionContext context) {
        return Arrays.stream(context.getRequiredTestClass().getAnnotationsByType(KnownGap.class))
                .filter(known -> known.test().equals(context.getRequiredTestMethod().getName()))
                .findFirst();
    }
}
