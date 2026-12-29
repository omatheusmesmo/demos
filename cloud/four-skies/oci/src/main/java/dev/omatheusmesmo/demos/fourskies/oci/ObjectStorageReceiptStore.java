package dev.omatheusmesmo.demos.fourskies.oci;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.Optional;

import com.oracle.bmc.model.BmcException;
import com.oracle.bmc.objectstorage.ObjectStorageClient;
import com.oracle.bmc.objectstorage.model.CreatePreauthenticatedRequestDetails;
import com.oracle.bmc.objectstorage.model.CreatePreauthenticatedRequestDetails.AccessType;
import com.oracle.bmc.objectstorage.requests.CreatePreauthenticatedRequestRequest;
import com.oracle.bmc.objectstorage.requests.DeleteObjectRequest;
import com.oracle.bmc.objectstorage.requests.GetNamespaceRequest;
import com.oracle.bmc.objectstorage.requests.GetObjectRequest;
import com.oracle.bmc.objectstorage.requests.PutObjectRequest;
import com.oracle.bmc.objectstorage.responses.GetObjectResponse;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptFile;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptFormat;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptId;
import dev.omatheusmesmo.demos.fourskies.receipt.ReceiptStore;
import dev.omatheusmesmo.demos.fourskies.receipt.SignedRequest;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * OCI signs nothing on the client: a pre-authenticated request is a resource of the bucket, created by a call to the
 * service. It does not cover the media type of the upload.
 */
@ApplicationScoped
public class ObjectStorageReceiptStore implements ReceiptStore {

    private static final int NOT_FOUND = 404;
    private static final int PRECONDITION_FAILED = 412;

    private final ObjectStorageClient objects;
    private final String bucket;

    ObjectStorageReceiptStore(ObjectStorageClient objects, @ConfigProperty(name = "four-skies.bucket") String bucket) {
        this.objects = objects;
        this.bucket = bucket;
    }

    @Override
    public SignedRequest allowUpload(ReceiptId id, ReceiptFormat format, Duration validity) {
        return signed("PUT", id, AccessType.ObjectWrite, validity, Map.of("Content-Type", format.mediaType()));
    }

    @Override
    public SignedRequest allowDownload(ReceiptId id, Duration validity) {
        return signed("GET", id, AccessType.ObjectRead, validity, Map.of());
    }

    @Override
    public boolean storeIfAbsent(ReceiptId id, ReceiptFile file) {
        try {
            objects.putObject(PutObjectRequest.builder()
                    .namespaceName(namespace()).bucketName(bucket).objectName(id.toString())
                    .contentType(file.format().mediaType())
                    .contentLength((long) file.content().length)
                    .putObjectBody(new ByteArrayInputStream(file.content()))
                    .ifNoneMatch("*")
                    .build());
            return true;
        } catch (BmcException e) {
            if (e.getStatusCode() == PRECONDITION_FAILED) {
                return false;
            }
            throw e;
        }
    }

    @Override
    public Optional<ReceiptFile> find(ReceiptId id) {
        try {
            GetObjectResponse response = objects.getObject(GetObjectRequest.builder()
                    .namespaceName(namespace()).bucketName(bucket).objectName(id.toString()).build());
            try (InputStream content = response.getInputStream()) {
                return Optional.of(new ReceiptFile(ReceiptFormat.of(response.getContentType()), content.readAllBytes()));
            }
        } catch (BmcException e) {
            if (e.getStatusCode() == NOT_FOUND) {
                return Optional.empty();
            }
            throw e;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void delete(ReceiptId id) {
        try {
            objects.deleteObject(DeleteObjectRequest.builder()
                    .namespaceName(namespace()).bucketName(bucket).objectName(id.toString()).build());
        } catch (BmcException e) {
            if (e.getStatusCode() != NOT_FOUND) {
                throw e;
            }
        }
    }

    private SignedRequest signed(String method, ReceiptId id, AccessType access, Duration validity,
            Map<String, String> headers) {
        Instant expiresAt = Instant.now().plus(validity);
        String path = objects.createPreauthenticatedRequest(CreatePreauthenticatedRequestRequest.builder()
                .namespaceName(namespace()).bucketName(bucket)
                .createPreauthenticatedRequestDetails(CreatePreauthenticatedRequestDetails.builder()
                        .name(method + " " + id)
                        .objectName(id.toString())
                        .accessType(access)
                        .timeExpires(Date.from(expiresAt))
                        .build())
                .build()).getPreauthenticatedRequest().getAccessUri();
        return new SignedRequest(method, URI.create(objects.getEndpoint() + path), headers, expiresAt);
    }

    private String namespace() {
        return objects.getNamespace(GetNamespaceRequest.builder().build()).getValue();
    }
}
