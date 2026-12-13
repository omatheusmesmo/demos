package dev.omatheusmesmo.demo.profiling.health;

import dev.omatheusmesmo.demo.profiling.audit.AuditCacheService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;

/**
 * Readiness probe exposing current audit cache footprint alongside service availability.
 */
@Readiness
@ApplicationScoped
public class ServiceReadinessCheck implements HealthCheck {

    private final AuditCacheService auditCacheService;

    @Inject
    public ServiceReadinessCheck(AuditCacheService auditCacheService) {
        this.auditCacheService = auditCacheService;
    }

    @Override
    public HealthCheckResponse call() {
        AuditCacheService.AuditCacheStatus status = auditCacheService.status();
        return HealthCheckResponse.named("checkout-profiling-service")
                .up()
                .withData("auditCacheEntries", status.entries())
                .withData("auditCacheRetainedBytes", status.retainedBytes())
                .build();
    }
}
