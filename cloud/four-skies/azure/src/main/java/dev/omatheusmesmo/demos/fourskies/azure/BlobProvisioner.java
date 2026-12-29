package dev.omatheusmesmo.demos.fourskies.azure;

import com.azure.storage.blob.BlobServiceClient;
import dev.omatheusmesmo.demos.fourskies.web.Provisioner;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@Singleton
public class BlobProvisioner implements Provisioner {

    private final BlobServiceClient blobs;
    private final String bucket;

    BlobProvisioner(BlobServiceClient blobs, @ConfigProperty(name = "four-skies.bucket") String bucket) {
        this.blobs = blobs;
        this.bucket = bucket;
    }

    @Override
    public void provision() {
        blobs.createBlobContainerIfNotExists(bucket);
    }
}
