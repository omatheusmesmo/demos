package dev.omatheusmesmo.demos.fourskies.gcp;

import com.google.cloud.storage.BucketInfo;
import com.google.cloud.storage.Storage;
import dev.omatheusmesmo.demos.fourskies.web.Provisioner;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@Singleton
public class CloudStorageProvisioner implements Provisioner {

    private final Storage storage;
    private final String bucket;

    CloudStorageProvisioner(Storage storage, @ConfigProperty(name = "four-skies.bucket") String bucket) {
        this.storage = storage;
        this.bucket = bucket;
    }

    @Override
    public void provision() {
        if (storage.get(bucket) == null) {
            storage.create(BucketInfo.of(bucket));
        }
    }
}
