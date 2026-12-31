package dev.omatheusmesmo.demos.rainyday.stock;

public interface Stock {

    /**
     * Takes one unit of the product.
     *
     * @throws SoldOutException when there is nothing left to take
     */
    void sell(String product);
}
