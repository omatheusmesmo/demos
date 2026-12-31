package dev.omatheusmesmo.demos.rainyday.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import jakarta.inject.Inject;

import org.jboss.logging.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dev.omatheusmesmo.demos.rainyday.Aws;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class StockTest {

    private static final Logger LOG = Logger.getLogger(StockTest.class);
    private static final int CUSTOMERS = 50;

    @Inject
    Aws aws;

    @Inject
    StockTable table;

    @Inject
    ReadThenWriteStock readThenWrite;

    @Inject
    AtomicStock atomic;

    private final String product = "mug-" + UUID.randomUUID();

    @BeforeEach
    void stockUp() {
        aws.table(StockTable.NAME, "product");
        table.setQuantity(product, 200);
    }

    @Test
    void oneCustomerAtATimeHidesTheProblem() {
        for (int customer = 0; customer < CUSTOMERS; customer++) {
            readThenWrite.sell(product);
        }

        assertThat(table.quantityOf(product)).isEqualTo(150);
    }

    @Test
    void readThenWriteLosesSalesMadeAtTheSameTime() {
        sellAtTheSameTime(readThenWrite);

        int quantity = table.quantityOf(product);
        LOG.infof("read then write: %d sales, 200 -> %d, %d sales counted", CUSTOMERS, quantity, 200 - quantity);
        assertThat(quantity).isGreaterThan(150);
    }

    @Test
    void atomicUpdateCountsEverySale() {
        sellAtTheSameTime(atomic);

        assertThat(table.quantityOf(product)).isEqualTo(150);
    }

    @Test
    void atomicUpdateNeverSellsWhatIsNotThere() {
        table.setQuantity(product, 1);
        atomic.sell(product);

        assertThatExceptionOfType(SoldOutException.class).isThrownBy(() -> atomic.sell(product));
        assertThat(table.quantityOf(product)).isZero();
    }

    private void sellAtTheSameTime(Stock stock) {
        CountDownLatch open = new CountDownLatch(1);
        try (ExecutorService customers = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int customer = 0; customer < CUSTOMERS; customer++) {
                customers.submit(() -> {
                    open.await();
                    stock.sell(product);
                    return null;
                });
            }
            open.countDown();
        }
    }
}
