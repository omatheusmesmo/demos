package dev.omatheusmesmo.demos.rainyday.orders;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.inject.Inject;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dev.omatheusmesmo.demos.rainyday.Aws;
import dev.omatheusmesmo.demos.rainyday.Aws.Queues;
import dev.omatheusmesmo.demos.rainyday.stock.AtomicStock;
import dev.omatheusmesmo.demos.rainyday.stock.StockTable;
import io.quarkus.test.junit.QuarkusTest;

/**
 * The queue hides a message for two seconds and gives up after three deliveries. The slow worker needs three seconds.
 */
@QuarkusTest
class OrderQueueTest {

    private static final Duration VISIBILITY = Duration.ofSeconds(2);
    private static final Duration SLOW_WORK = Duration.ofSeconds(3);
    private static final int MAX_RECEIVES = 3;

    @Inject
    Aws aws;

    @Inject
    OrderQueue queue;

    @Inject
    StockTable table;

    @Inject
    AtomicStock stock;

    @Inject
    OncePerOrder oncePerOrder;

    private final Order order = new Order(UUID.randomUUID().toString(), "mug-" + UUID.randomUUID());
    private Queues queues;

    @BeforeEach
    void placeOneOrder() {
        aws.table(StockTable.NAME, "product");
        aws.table(OncePerOrder.TABLE, "id");
        table.setQuantity(order.product(), 10);
        queues = aws.queues(VISIBILITY, MAX_RECEIVES);
        queue.send(queues.orders(), order);
    }

    @Test
    void fastWorkerTakesOneUnit() {
        queue.handleNext(queues.orders(), received -> stock.sell(received.product()));

        assertThat(queue.handleNext(queues.orders(), received -> stock.sell(received.product()))).isFalse();
        assertThat(table.quantityOf(order.product())).isEqualTo(9);
    }

    @Test
    void crashingWorkerTakesOneUnitForEachDelivery() {
        deliverUntilTheQueueGivesUp(received -> stock.sell(received.product()));

        assertThat(table.quantityOf(order.product())).isEqualTo(7);
        assertThat(deadLetters()).containsExactly(order);
    }

    @Test
    void crashingWorkerTakesOneUnitWhenItRemembersTheOrder() {
        deliverUntilTheQueueGivesUp(oncePerOrder);

        assertThat(table.quantityOf(order.product())).isEqualTo(9);
    }

    @Test
    void slowWorkerSharesItsOrderWithAnotherWorker() throws InterruptedException {
        Thread slow = Thread.ofVirtual().start(() -> queue.handleNext(queues.orders(), received -> {
            pause(SLOW_WORK);
            stock.sell(received.product());
        }));
        pause(VISIBILITY.plusMillis(300));

        boolean deliveredAgain = queue.handleNext(queues.orders(), received -> stock.sell(received.product()));
        slow.join();

        assertThat(deliveredAgain).isTrue();
        assertThat(table.quantityOf(order.product())).isEqualTo(8);
    }

    private void deliverUntilTheQueueGivesUp(OrderHandler handler) {
        for (int delivery = 1; delivery <= MAX_RECEIVES; delivery++) {
            assertThat(deliverAndCrash(handler)).as("delivery %d", delivery).isTrue();
        }
        assertThat(deliverAndCrash(handler)).as("one more delivery").isFalse();
    }

    private boolean deliverAndCrash(OrderHandler handler) {
        try {
            return queue.handleNext(queues.orders(), received -> {
                handler.handle(received);
                throw new WorkerCrash();
            });
        } catch (WorkerCrash _) {
            return true;
        }
    }

    private List<Order> deadLetters() {
        List<Order> orders = new ArrayList<>();
        queue.handleNext(queues.deadLetters(), orders::add);
        return orders;
    }

    private static void pause(Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * The worker did its job and died before it could delete the message.
     */
    private static class WorkerCrash extends RuntimeException {
    }
}
