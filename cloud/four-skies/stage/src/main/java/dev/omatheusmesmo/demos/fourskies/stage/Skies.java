package dev.omatheusmesmo.demos.fourskies.stage;

import java.net.URI;
import java.util.Map;

import io.smallrye.config.ConfigMapping;

@ConfigMapping(prefix = "stage")
public interface Skies {

    Map<String, URI> skies();
}
