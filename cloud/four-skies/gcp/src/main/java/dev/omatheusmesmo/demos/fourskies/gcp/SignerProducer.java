package dev.omatheusmesmo.demos.fourskies.gcp;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.auth.ServiceAccountSigner;
import com.google.auth.oauth2.ServiceAccountCredentials;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Signed URLs need the key of a service account, which the {@code Storage} client does not have when it talks to an
 * emulator.
 */
@Singleton
public class SignerProducer {

    @Produces
    @Singleton
    ServiceAccountSigner signer(@ConfigProperty(name = "four-skies.signer.account") String account,
            @ConfigProperty(name = "four-skies.signer.private-key-file") Path privateKey) throws IOException {
        return ServiceAccountCredentials.fromPkcs8(null, account, Files.readString(privateKey), null, null);
    }
}
