package dev.omatheusmesmo.demos.fourskies.aws;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.omatheusmesmo.demos.fourskies.contract.Emulator;

public class FlociAws extends Emulator {

    public FlociAws() {
        super("floci/floci:2.7.0", 4566, Map.of("FLOCI_AUTH_VALIDATE_SIGNATURES", "true"));
    }

    @Override
    protected Map<String, String> configuration(String endpoint) {
        Map<String, String> configuration = new HashMap<>();
        for (String service : List.of("quarkus.s3", "quarkus.sqs")) {
            configuration.put(service + ".endpoint-override", endpoint);
            configuration.put(service + ".aws.region", "us-east-1");
            configuration.put(service + ".aws.credentials.type", "static");
            configuration.put(service + ".aws.credentials.static-provider.access-key-id", "test");
            configuration.put(service + ".aws.credentials.static-provider.secret-access-key", "test");
        }
        return configuration;
    }
}
