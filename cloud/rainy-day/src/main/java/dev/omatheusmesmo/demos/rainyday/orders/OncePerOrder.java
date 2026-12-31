package dev.omatheusmesmo.demos.rainyday.orders;

import java.util.Map;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;

import dev.omatheusmesmo.demos.rainyday.stock.SoldOutException;
import dev.omatheusmesmo.demos.rainyday.stock.StockTable;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

/**
 * Records the order and takes the unit in one transaction, so a second delivery of the same order changes nothing.
 */
@ApplicationScoped
@Typed(OncePerOrder.class)
public class OncePerOrder implements OrderHandler {

    public static final String TABLE = "handled-orders";

    private static final String CONDITION_FAILED = "ConditionalCheckFailed";

    private final DynamoDbClient dynamoDb;

    public OncePerOrder(DynamoDbClient dynamoDb) {
        this.dynamoDb = dynamoDb;
    }

    @Override
    public void handle(Order order) {
        try {
            dynamoDb.transactWriteItems(request -> request.transactItems(record(order), takeOneUnit(order)));
        } catch (TransactionCanceledException e) {
            if (failedCondition(e, 0)) {
                return;
            }
            if (failedCondition(e, 1)) {
                throw new SoldOutException(order.product(), e);
            }
            throw e;
        }
    }

    private static TransactWriteItem record(Order order) {
        return TransactWriteItem.builder()
                .put(put -> put.tableName(TABLE)
                        .item(Map.of("id", AttributeValue.fromS(order.id())))
                        .conditionExpression("attribute_not_exists(id)"))
                .build();
    }

    private static TransactWriteItem takeOneUnit(Order order) {
        return TransactWriteItem.builder()
                .update(update -> update.tableName(StockTable.NAME)
                        .key(StockTable.keyOf(order.product()))
                        .updateExpression("SET quantity = quantity - :one")
                        .conditionExpression("quantity >= :one")
                        .expressionAttributeValues(Map.of(":one", StockTable.number(1))))
                .build();
    }

    private static boolean failedCondition(TransactionCanceledException e, int item) {
        return CONDITION_FAILED.equals(e.cancellationReasons().get(item).code());
    }
}
