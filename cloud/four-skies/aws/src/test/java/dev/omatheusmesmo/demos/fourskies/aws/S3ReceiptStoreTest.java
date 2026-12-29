package dev.omatheusmesmo.demos.fourskies.aws;

import java.util.Set;

import dev.omatheusmesmo.demos.fourskies.contract.ReceiptStoreContract;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
@QuarkusTestResource(FlociAws.class)
class S3ReceiptStoreTest extends ReceiptStoreContract {

    @Override
    protected Set<String> refusals() {
        return Set.of("AccessDenied", "SignatureDoesNotMatch");
    }
}
