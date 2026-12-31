package dev.omatheusmesmo.demos.rainyday.stock;

import java.util.Map;

import jakarta.enterprise.context.ApplicationScoped;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

@ApplicationScoped
public class StockTable {

    public static final String NAME = "stock";

    private final DynamoDbClient dynamoDb;

    public StockTable(DynamoDbClient dynamoDb) {
        this.dynamoDb = dynamoDb;
    }

    public int quantityOf(String product) {
        Map<String, AttributeValue> item = dynamoDb
                .getItem(request -> request.tableName(NAME).key(keyOf(product)).consistentRead(true))
                .item();
        return Integer.parseInt(item.get("quantity").n());
    }

    public void setQuantity(String product, int quantity) {
        dynamoDb.putItem(request -> request.tableName(NAME)
                .item(Map.of("product", AttributeValue.fromS(product), "quantity", number(quantity))));
    }

    public static Map<String, AttributeValue> keyOf(String product) {
        return Map.of("product", AttributeValue.fromS(product));
    }

    public static AttributeValue number(int value) {
        return AttributeValue.fromN(Integer.toString(value));
    }
}
