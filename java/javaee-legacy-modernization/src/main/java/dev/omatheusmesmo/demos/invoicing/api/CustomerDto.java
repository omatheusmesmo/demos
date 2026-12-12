package dev.omatheusmesmo.demos.invoicing.api;

import dev.omatheusmesmo.demos.invoicing.domain.Customer;

public record CustomerDto(String code, String name, String tier) {

    public static CustomerDto of(Customer customer) {
        return new CustomerDto(
                customer.getCode(),
                customer.getName(),
                customer.getTier().name());
    }
}
