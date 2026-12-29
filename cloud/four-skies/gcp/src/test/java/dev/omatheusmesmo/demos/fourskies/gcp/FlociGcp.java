package dev.omatheusmesmo.demos.fourskies.gcp;

import java.util.Map;

import dev.omatheusmesmo.demos.fourskies.contract.Emulator;

public class FlociGcp extends Emulator {

    public FlociGcp() {
        super("floci/floci-gcp:0.16.0", 4588, Map.of());
    }

    @Override
    protected Map<String, String> configuration(String endpoint) {
        return Map.of(
                "quarkus.google.cloud.project-id", "floci-local",
                "quarkus.google.cloud.storage.host-override", endpoint,
                "quarkus.google.cloud.pubsub.emulator-host", endpoint.substring("http://".length()),
                "four-skies.signer.account", "receipts@floci-local.iam.gserviceaccount.com",
                "four-skies.signer.private-key-file", throwawayKeyFile());
    }
}
