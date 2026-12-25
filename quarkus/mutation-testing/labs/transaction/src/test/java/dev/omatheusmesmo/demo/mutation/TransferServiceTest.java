package dev.omatheusmesmo.demo.mutation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.inject.Inject;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class TransferServiceTest {

    @Inject
    Accounts accounts;

    @Inject
    TransferService service;

    @BeforeEach
    void openTheAccounts() {
        accounts.open("ana", 100);
        accounts.open("bia", 0);
    }

    @Test
    void moneyArrives() {
        service.transfer("ana", "bia", 30);
        assertEquals(70, accounts.balance("ana"));
        assertEquals(30, accounts.balance("bia"));
    }
}
