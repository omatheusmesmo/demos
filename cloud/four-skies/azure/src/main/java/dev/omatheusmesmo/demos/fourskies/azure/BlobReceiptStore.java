package dev.omatheusmesmo.demos.fourskies.azure;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;

import com.azure.core.util.BinaryData;
import com.azure.core.util.Context;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.models.BlobDownloadContentResponse;
import com.azure.storage.blob.models.BlobErrorCode;
import com.azure.storage.blob.models.BlobHttpHeaders;
import com.azure.storage.blob.models.BlobRequestConditions;
import com.azure.storage.blob.models.BlobStorageException;
import com.azure.storage.blob.options.BlobParallelUploadOptions;
import com.azure.storage.blob.sas.BlobSasPermission;
import com.azure.storage.blob.sas.BlobServiceSasSignatureValues;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptFile;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptFormat;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptId;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptStore;
import dev.omatheusmesmo.demos.fourskies.receipt.SignedRequest;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class BlobReceiptStore implements ReceiptStore {

    private final BlobServiceClient blobs;
    private final String container;

    BlobReceiptStore(BlobServiceClient blobs, @ConfigProperty(name = "four-skies.bucket") String container) {
        this.blobs = blobs;
        this.container = container;
    }

    /**
     * A shared access signature does not cover the media type, so nothing stops the client from sending another one.
     */
    @Override
    public SignedRequest allowUpload(ReceiptId id, ReceiptFormat format, Duration validity) {
        return signed("PUT", id, new BlobSasPermission().setCreatePermission(true).setWritePermission(true), validity,
                Map.of("x-ms-blob-type", "BlockBlob", "Content-Type", format.mediaType()));
    }

    @Override
    public SignedRequest allowDownload(ReceiptId id, Duration validity) {
        return signed("GET", id, new BlobSasPermission().setReadPermission(true), validity, Map.of());
    }

    @Override
    public boolean storeIfAbsent(ReceiptId id, ReceiptFile file) {
        try {
            blob(id).uploadWithResponse(new BlobParallelUploadOptions(BinaryData.fromBytes(file.content()))
                    .setHeaders(new BlobHttpHeaders().setContentType(file.format().mediaType()))
                    .setRequestConditions(new BlobRequestConditions().setIfNoneMatch("*")), null, Context.NONE);
            return true;
        } catch (BlobStorageException e) {
            if (BlobErrorCode.BLOB_ALREADY_EXISTS.equals(e.getErrorCode())) {
                return false;
            }
            throw e;
        }
    }

    @Override
    public Optional<ReceiptFile> find(ReceiptId id) {
        try {
            BlobDownloadContentResponse response = blob(id).downloadContentWithResponse(null, null, null, Context.NONE);
            return Optional.of(new ReceiptFile(ReceiptFormat.of(response.getDeserializedHeaders().getContentType()),
                    response.getValue().toBytes()));
        } catch (BlobStorageException e) {
            if (BlobErrorCode.BLOB_NOT_FOUND.equals(e.getErrorCode())) {
                return Optional.empty();
            }
            throw e;
        }
    }

    @Override
    public void delete(ReceiptId id) {
        blob(id).deleteIfExists();
    }

    private SignedRequest signed(String method, ReceiptId id, BlobSasPermission permission, Duration validity,
            Map<String, String> headers) {
        Instant expiresAt = Instant.now().plus(validity);
        BlobClient blob = blob(id);
        String signature = blob.generateSas(
                new BlobServiceSasSignatureValues(expiresAt.atOffset(ZoneOffset.UTC), permission));
        return new SignedRequest(method, URI.create(blob.getBlobUrl() + "?" + signature), headers, expiresAt);
    }

    private BlobClient blob(ReceiptId id) {
        return blobs.getBlobContainerClient(container).getBlobClient(id.toString());
    }
}
