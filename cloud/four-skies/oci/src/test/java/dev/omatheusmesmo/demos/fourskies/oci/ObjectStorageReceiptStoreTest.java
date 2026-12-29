package dev.omatheusmesmo.demos.fourskies.oci;

import java.util.Set;

import dev.omatheusmesmo.demos.fourskies.contract.ReceiptStoreContract;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
@QuarkusTestResource(FlociOci.class)
class ObjectStorageReceiptStoreTest extends ReceiptStoreContract {

    @Override
    protected Set<String> refusals() {
        return Set.of("NotAuthorizedOrNotFound");
    }
}
