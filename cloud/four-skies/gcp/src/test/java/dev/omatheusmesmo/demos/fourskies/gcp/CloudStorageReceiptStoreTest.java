package dev.omatheusmesmo.demos.fourskies.gcp;

import java.util.Set;

import dev.omatheusmesmo.demos.fourskies.contract.KnownGap;
import dev.omatheusmesmo.demos.fourskies.contract.ReceiptStoreContract;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
@QuarkusTestResource(FlociGcp.class)
@KnownGap(test = "anUploadPermissionIsOnlyForItsReceipt", reason = CloudStorageReceiptStoreTest.UNVERIFIED, issue = CloudStorageReceiptStoreTest.ISSUE)
@KnownGap(test = "aDownloadPermissionIsOnlyForItsReceipt", reason = CloudStorageReceiptStoreTest.UNVERIFIED, issue = CloudStorageReceiptStoreTest.ISSUE)
@KnownGap(test = "anUploadPermissionCannotRead", reason = CloudStorageReceiptStoreTest.UNVERIFIED, issue = CloudStorageReceiptStoreTest.ISSUE)
@KnownGap(test = "aDownloadPermissionCannotWrite", reason = CloudStorageReceiptStoreTest.UNVERIFIED, issue = CloudStorageReceiptStoreTest.ISSUE)
class CloudStorageReceiptStoreTest extends ReceiptStoreContract {

    static final String UNVERIFIED = "floci-gcp does not verify the signature of a signed URL";
    static final String ISSUE = "https://github.com/floci-io/floci-gcp/issues/980";

    @Override
    protected Set<String> refusals() {
        return Set.of("ExpiredToken", "SignatureDoesNotMatch");
    }
}
