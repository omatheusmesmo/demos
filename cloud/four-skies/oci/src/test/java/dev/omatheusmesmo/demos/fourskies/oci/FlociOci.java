package dev.omatheusmesmo.demos.fourskies.oci;

import java.util.Map;

import dev.omatheusmesmo.demos.fourskies.contract.Emulator;

public class FlociOci extends Emulator {

    private static final String TENANCY = "ocid1.tenancy.oc1..fourskies";

    public FlociOci() {
        super("floci/floci-oci:0.9.1", 4599, Map.of());
    }

    @Override
    protected Map<String, String> configuration(String endpoint) {
        return Map.of(
                "quarkus.oracle-cloud.region", "us-ashburn-1",
                "quarkus.oracle-cloud.object-storage.endpoint-override", endpoint,
                "quarkus.oracle-cloud.queue.endpoint-override", endpoint,
                "quarkus.oracle-cloud.queue.messages-endpoint", endpoint,
                "quarkus.oracle-cloud.auth.type", "api-key",
                "quarkus.oracle-cloud.auth.api-key.tenant-id", TENANCY,
                "quarkus.oracle-cloud.auth.api-key.user-id", "ocid1.user.oc1..fourskies",
                "quarkus.oracle-cloud.auth.api-key.fingerprint", "00:11:22:33:44:55:66:77:88:99:aa:bb:cc:dd:ee:ff",
                "quarkus.oracle-cloud.auth.api-key.private-key-file", throwawayKeyFile());
    }
}
