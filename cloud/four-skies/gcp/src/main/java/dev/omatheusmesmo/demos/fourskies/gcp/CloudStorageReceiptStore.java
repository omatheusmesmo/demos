package dev.omatheusmesmo.demos.fourskies.gcp;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import com.google.auth.ServiceAccountSigner;
import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.HttpMethod;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.Storage.BlobTargetOption;
import com.google.cloud.storage.Storage.SignUrlOption;
import com.google.cloud.storage.StorageException;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptFile;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptFormat;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptId;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptStore;
import dev.omatheusmesmo.demos.fourskies.receipt.SignedRequest;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class CloudStorageReceiptStore implements ReceiptStore {

    private static final int PRECONDITION_FAILED = 412;

    private final Storage storage;
    private final ServiceAccountSigner signer;
    private final String bucket;

    CloudStorageReceiptStore(Storage storage, ServiceAccountSigner signer,
            @ConfigProperty(name = "four-skies.bucket") String bucket) {
        this.storage = storage;
        this.signer = signer;
        this.bucket = bucket;
    }

    @Override
    public SignedRequest allowUpload(ReceiptId id, ReceiptFormat format, Duration validity) {
        return signed(HttpMethod.PUT, BlobInfo.newBuilder(bucket, id.toString()).setContentType(format.mediaType()).build(),
                validity, Map.of("Content-Type", format.mediaType()), SignUrlOption.withContentType());
    }

    @Override
    public SignedRequest allowDownload(ReceiptId id, Duration validity) {
        return signed(HttpMethod.GET, BlobInfo.newBuilder(bucket, id.toString()).build(), validity, Map.of());
    }

    @Override
    public boolean storeIfAbsent(ReceiptId id, ReceiptFile file) {
        try {
            storage.create(BlobInfo.newBuilder(bucket, id.toString()).setContentType(file.format().mediaType()).build(),
                    file.content(), BlobTargetOption.doesNotExist());
            return true;
        } catch (StorageException e) {
            if (e.getCode() == PRECONDITION_FAILED) {
                return false;
            }
            throw e;
        }
    }

    @Override
    public Optional<ReceiptFile> find(ReceiptId id) {
        Blob blob = storage.get(BlobId.of(bucket, id.toString()));
        return Optional.ofNullable(blob)
                .map(found -> new ReceiptFile(ReceiptFormat.of(found.getContentType()), found.getContent()));
    }

    @Override
    public void delete(ReceiptId id) {
        storage.delete(BlobId.of(bucket, id.toString()));
    }

    private SignedRequest signed(HttpMethod method, BlobInfo blob, Duration validity, Map<String, String> headers,
            SignUrlOption... extra) {
        List<SignUrlOption> options = new ArrayList<>(List.of(extra));
        options.add(SignUrlOption.withV4Signature());
        options.add(SignUrlOption.httpMethod(method));
        options.add(SignUrlOption.signWith(signer));
        options.add(SignUrlOption.withHostName(storage.getOptions().getHost()));
        String url = storage.signUrl(blob, validity.toSeconds(), TimeUnit.SECONDS, options.toArray(SignUrlOption[]::new))
                .toString();
        return new SignedRequest(method.name(), URI.create(url), headers, Instant.now().plus(validity));
    }
}
