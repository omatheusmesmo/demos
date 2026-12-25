package dev.omatheusmesmo.demo.mutation;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class TransferService {

    private final Accounts accounts;

    TransferService(Accounts accounts) {
        this.accounts = accounts;
    }

    @Transactional
    public void transfer(String from, String to, int amount) {
        accounts.add(from, -amount);
        accounts.add(to, amount);
    }
}
