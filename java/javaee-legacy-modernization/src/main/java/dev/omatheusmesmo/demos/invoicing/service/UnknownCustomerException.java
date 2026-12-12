package dev.omatheusmesmo.demos.invoicing.service;

public class UnknownCustomerException extends RuntimeException {

    public UnknownCustomerException(String code) {
        super("Unknown customer: " + code);
    }
}
