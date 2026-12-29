package dev.omatheusmesmo.demos.fourskies.aws;

import dev.omatheusmesmo.demos.fourskies.web.Provisioner;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import software.amazon.awssdk.services.s3.S3Client;

@Singleton
public class S3Provisioner implements Provisioner {

    private final S3Client s3;
    private final String bucket;

    S3Provisioner(S3Client s3, @ConfigProperty(name = "four-skies.bucket") String bucket) {
        this.s3 = s3;
        this.bucket = bucket;
    }

    @Override
    public void provision() {
        if (s3.listBuckets().buckets().stream().noneMatch(existing -> existing.name().equals(bucket))) {
            s3.createBucket(create -> create.bucket(bucket));
        }
    }
}
