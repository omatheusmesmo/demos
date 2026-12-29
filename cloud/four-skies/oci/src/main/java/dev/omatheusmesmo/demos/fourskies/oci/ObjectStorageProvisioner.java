package dev.omatheusmesmo.demos.fourskies.oci;

import com.oracle.bmc.model.BmcException;
import com.oracle.bmc.objectstorage.ObjectStorageClient;
import com.oracle.bmc.objectstorage.model.CreateBucketDetails;
import com.oracle.bmc.objectstorage.requests.CreateBucketRequest;
import com.oracle.bmc.objectstorage.requests.GetNamespaceRequest;
import dev.omatheusmesmo.demos.fourskies.web.Provisioner;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@Singleton
public class ObjectStorageProvisioner implements Provisioner {

    private static final int CONFLICT = 409;

    private final ObjectStorageClient objects;
    private final String bucket;
    private final String compartment;

    ObjectStorageProvisioner(ObjectStorageClient objects, @ConfigProperty(name = "four-skies.bucket") String bucket,
            @ConfigProperty(name = "quarkus.oracle-cloud.auth.api-key.tenant-id") String compartment) {
        this.objects = objects;
        this.bucket = bucket;
        this.compartment = compartment;
    }

    @Override
    public void provision() {
        try {
            objects.createBucket(CreateBucketRequest.builder()
                    .namespaceName(objects.getNamespace(GetNamespaceRequest.builder().build()).getValue())
                    .createBucketDetails(CreateBucketDetails.builder().name(bucket).compartmentId(compartment).build())
                    .build());
        } catch (BmcException e) {
            if (e.getStatusCode() != CONFLICT) {
                throw e;
            }
        }
    }
}
