package dev.omatheusmesmo.demos.fourskies.azure;

import java.util.Map;

import dev.omatheusmesmo.demos.fourskies.contract.Emulator;

public class FlociAzure extends Emulator {

    private static final String ACCOUNT = "devstoreaccount1";
    private static final String DOCUMENTED_EMULATOR_KEY = "Eby8vdM02xNOcqFlqUwJPLlmEtlCDXJ1OUzFT50uSRZ6IFsuFq2UVErCz4I6tq/K1SZFPTOtr/KBHBeksoGMGw==";

    public FlociAzure() {
        super("floci/floci-az:0.20.0", 4577, Map.of("FLOCI_AZ_PARITY", "strict"));
    }

    @Override
    protected Map<String, String> configuration(String endpoint) {
        return Map.of("four-skies.storage.connection-string",
                "DefaultEndpointsProtocol=http;AccountName=%1$s;AccountKey=%2$s;BlobEndpoint=%3$s/%1$s;QueueEndpoint=%3$s/%1$s-queue;"
                        .formatted(ACCOUNT, DOCUMENTED_EMULATOR_KEY, endpoint));
    }
}
