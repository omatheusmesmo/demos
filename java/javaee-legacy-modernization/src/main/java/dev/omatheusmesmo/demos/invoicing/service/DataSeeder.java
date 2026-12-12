package dev.omatheusmesmo.demos.invoicing.service;

import dev.omatheusmesmo.demos.invoicing.domain.Customer;
import dev.omatheusmesmo.demos.invoicing.domain.CustomerTier;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class DataSeeder {

    @Inject
    EntityManager em;

    @Transactional
    void onStart(@Observes StartupEvent event) {
        em.persist(new Customer("ACME", "Acme Corporation", CustomerTier.GOLD));
        em.persist(new Customer("GLOBEX", "Globex Inc.", CustomerTier.SILVER));
        em.persist(new Customer("INITECH", "Initech LLC", CustomerTier.STANDARD));
    }
}
