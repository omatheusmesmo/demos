package dev.omatheusmesmo.demos.fourskies.azure;

import java.util.Set;

import dev.omatheusmesmo.demos.fourskies.contract.ReceiptStoreContract;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
@QuarkusTestResource(FlociAzure.class)
class BlobReceiptStoreTest extends ReceiptStoreContract {

    @Override
    protected Set<String> refusals() {
        return Set.of("AuthenticationFailed", "AuthorizationPermissionMismatch");
    }
}
