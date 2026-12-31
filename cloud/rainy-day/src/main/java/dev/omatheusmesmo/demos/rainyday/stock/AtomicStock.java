package dev.omatheusmesmo.demos.rainyday.stock;

import java.util.Map;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

/**
 * Sends the subtraction to DynamoDB, which applies one update of an item at a time.
 */
@ApplicationScoped
@Typed(AtomicStock.class)
public class AtomicStock implements Stock {

    private final DynamoDbClient dynamoDb;

    public AtomicStock(DynamoDbClient dynamoDb) {
        this.dynamoDb = dynamoDb;
    }

    @Override
    public void sell(String product) {
        try {
            dynamoDb.updateItem(request -> request.tableName(StockTable.NAME)
                    .key(StockTable.keyOf(product))
                    .updateExpression("SET quantity = quantity - :one")
                    .conditionExpression("quantity >= :one")
                    .expressionAttributeValues(Map.of(":one", StockTable.number(1))));
        } catch (ConditionalCheckFailedException e) {
            throw new SoldOutException(product, e);
        }
    }
}
