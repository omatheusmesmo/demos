package dev.omatheusmesmo.demos.rainyday.stock;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;

/**
 * Reads the quantity, subtracts in memory and writes it back. Correct for one customer at a time.
 */
@ApplicationScoped
@Typed(ReadThenWriteStock.class)
public class ReadThenWriteStock implements Stock {

    private final StockTable table;

    public ReadThenWriteStock(StockTable table) {
        this.table = table;
    }

    @Override
    public void sell(String product) {
        int quantity = table.quantityOf(product);
        if (quantity == 0) {
            throw new SoldOutException(product);
        }
        table.setQuantity(product, quantity - 1);
    }
}
