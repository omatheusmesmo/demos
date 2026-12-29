package dev.omatheusmesmo.demos.fourskies.contract;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Starts one Floci emulator for the tests. The system property {@code floci.image} replaces the pinned image, to run the
 * same contract against another release.
 */
public abstract class Emulator implements QuarkusTestResourceLifecycleManager {

    private final GenericContainer<?> container;
    private final int port;

    protected Emulator(String pinnedImage, int port, Map<String, String> environment) {
        this.port = port;
        String image = System.getProperty("floci.image", "");
        this.container = new GenericContainer<>(DockerImageName.parse(image.isBlank() ? pinnedImage : image))
                .withExposedPorts(port)
                .withEnv(environment);
    }

    protected abstract Map<String, String> configuration(String endpoint);

    @Override
    public Map<String, String> start() {
        container.start();
        Map<String, String> configuration = new HashMap<>(
                configuration("http://localhost:" + container.getMappedPort(port)));
        configuration.put("four-skies.provision", "true");
        configuration.put("four-skies.worker.enabled", "false");
        return configuration;
    }

    @Override
    public void stop() {
        container.stop();
    }

    /**
     * A key the emulator has never seen, in the PEM file the clients of a cloud expect.
     */
    protected static String throwawayKeyFile() {
        try {
            byte[] key = KeyPairGenerator.getInstance("RSA").generateKeyPair().getPrivate().getEncoded();
            Path file = Files.createTempFile("four-skies", ".pem");
            file.toFile().deleteOnExit();
            Files.writeString(file, "-----BEGIN PRIVATE KEY-----\n" + Base64.getMimeEncoder().encodeToString(key)
                    + "\n-----END PRIVATE KEY-----\n");
            return file.toString();
        } catch (NoSuchAlgorithmException | IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
