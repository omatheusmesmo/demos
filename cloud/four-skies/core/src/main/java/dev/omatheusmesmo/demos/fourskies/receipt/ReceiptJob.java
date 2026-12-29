package dev.omatheusmesmo.demos.fourskies.receipt;

/**
 * A job in the hands of one worker. Both methods do nothing when the lease has ended.
 */
public interface ReceiptJob {

    ReceiptId receipt();

    /**
     * @return 1 for the first delivery
     */
    int attempt();

    void done();

    void giveBack();
}
