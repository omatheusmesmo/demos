package dev.omatheusmesmo.demos.fourskies.aws;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptFile;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptFormat;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptId;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptStore;
import dev.omatheusmesmo.demos.fourskies.receipt.SignedRequest;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import software.amazon.awssdk.awscore.presigner.PresignedRequest;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@ApplicationScoped
public class S3ReceiptStore implements ReceiptStore {

    private static final int CONFLICT = 409;
    private static final int PRECONDITION_FAILED = 412;

    private final S3Client s3;
    private final S3Presigner presigner;
    private final String bucket;

    S3ReceiptStore(S3Client s3, S3Presigner presigner, @ConfigProperty(name = "four-skies.bucket") String bucket) {
        this.s3 = s3;
        this.presigner = presigner;
        this.bucket = bucket;
    }

    @Override
    public SignedRequest allowUpload(ReceiptId id, ReceiptFormat format, Duration validity) {
        return signed(presigner.presignPutObject(presign -> presign
                .signatureDuration(validity)
                .putObjectRequest(put -> put.bucket(bucket).key(id.toString()).contentType(format.mediaType()))));
    }

    @Override
    public SignedRequest allowDownload(ReceiptId id, Duration validity) {
        return signed(presigner.presignGetObject(presign -> presign
                .signatureDuration(validity)
                .getObjectRequest(get -> get.bucket(bucket).key(id.toString()))));
    }

    /**
     * S3 answers 412 when the object exists, and 409 when another write of the same object is still running.
     */
    @Override
    public boolean storeIfAbsent(ReceiptId id, ReceiptFile file) {
        while (true) {
            try {
                s3.putObject(put -> put.bucket(bucket).key(id.toString())
                        .contentType(file.format().mediaType()).ifNoneMatch("*"), RequestBody.fromBytes(file.content()));
                return true;
            } catch (S3Exception e) {
                if (e.statusCode() == PRECONDITION_FAILED) {
                    return false;
                }
                if (e.statusCode() != CONFLICT) {
                    throw e;
                }
            }
        }
    }

    @Override
    public Optional<ReceiptFile> find(ReceiptId id) {
        try {
            ResponseBytes<GetObjectResponse> object = s3.getObjectAsBytes(get -> get.bucket(bucket).key(id.toString()));
            return Optional.of(new ReceiptFile(ReceiptFormat.of(object.response().contentType()), object.asByteArray()));
        } catch (NoSuchKeyException e) {
            return Optional.empty();
        }
    }

    @Override
    public void delete(ReceiptId id) {
        s3.deleteObject(delete -> delete.bucket(bucket).key(id.toString()));
    }

    private static SignedRequest signed(PresignedRequest request) {
        Map<String, String> headers = new HashMap<>();
        request.signedHeaders().forEach((name, values) -> {
            if (!name.equalsIgnoreCase("host")) {
                headers.put(name, String.join(",", values));
            }
        });
        Instant expiresAt = request.expiration();
        return new SignedRequest(request.httpRequest().method().name(), URI.create(request.url().toString()), headers,
                expiresAt);
    }
}
