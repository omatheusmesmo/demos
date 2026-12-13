package dev.omatheusmesmo.demo.profiling;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
class ProfilingToolboxTest {

    @Test
    void paymentSignatureVerificationReturnsDigest() {
        given()
                .when().get("/api/v1/payments/verify-signature?payload=order-42&rounds=100")
                .then()
                .statusCode(200)
                .body("payload", is("order-42"))
                .body("rounds", is(100))
                .body("valid", is(true))
                .body("signature", notNullValue());
    }

    @Test
    void statementExportReportsAllocatedBytes() {
        given()
                .when().get("/api/v1/reports/statement?accountId=acct-99&lines=100")
                .then()
                .statusCode(200)
                .body("accountId", is("acct-99"))
                .body("lines", is(100))
                .body("allocatedBytes", greaterThan(0));
    }

    @Test
    void inventoryReservationRecordsContentionMetrics() {
        given()
                .when().get("/api/v1/inventory/reserve?sku=SKU-9&quantity=2&holdMillis=2")
                .then()
                .statusCode(200)
                .body("sku", is("SKU-9"))
                .body("quantity", is(2))
                .body("holdNanos", greaterThan(0))
                .body("thread", notNullValue());
    }

    @Test
    void auditCacheRetainsInspectsAndClearsSnapshots() {
        given()
                .when().delete("/api/v1/audit/snapshots")
                .then()
                .statusCode(200)
                .body("entries", equalTo(0))
                .body("retainedBytes", is(0));

        given()
                .when().post("/api/v1/audit/snapshots?megabytes=2&source=checkout")
                .then()
                .statusCode(200)
                .body("entries", is(1))
                .body("retainedBytes", is(2 * 1024 * 1024));

        given()
                .when().get("/api/v1/audit/snapshots")
                .then()
                .statusCode(200)
                .body("entries", is(1))
                .body("retainedBytes", is(2 * 1024 * 1024));

        given()
                .when().delete("/api/v1/audit/snapshots")
                .then()
                .statusCode(200)
                .body("entries", equalTo(0))
                .body("retainedBytes", is(0));
    }

    @Test
    void taxCalculationRunsOnVirtualThread() {
        given()
                .when().get("/api/v1/tax/calculate?region=BR&amountCents=10000")
                .then()
                .statusCode(200)
                .body("region", is("BR"))
                .body("taxCents", is(1500))
                .body("virtualThread", is(true));
    }

    @Test
    void readinessProbeIsUp() {
        given()
                .when().get("/q/health/ready")
                .then()
                .statusCode(200)
                .body("status", is("UP"));
    }

    @Test
    void prometheusMetricsEndpointExposesJvmMetrics() {
        given()
                .when().get("/q/metrics")
                .then()
                .statusCode(200)
                .body(containsString("jvm_memory_used_bytes"));
    }
}
