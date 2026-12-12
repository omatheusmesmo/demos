package dev.omatheusmesmo.demos.invoicing.rules;

import dev.omatheusmesmo.demos.invoicing.domain.CustomerTier;
import java.math.BigDecimal;
import java.math.RoundingMode;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class DiscountRuleEngine {

    @PostConstruct
    public void init() {
        // no-op: rules are compiled into this class
    }

    public synchronized BigDecimal discountFor(CustomerTier tier, BigDecimal subtotal) {
        // Arithmetic uses double to preserve the rounding behaviour of the original
        // JavaScript (Nashorn) rules: issued invoices carry amounts computed this way.
        double s = subtotal.doubleValue();
        double result;
        if (tier == CustomerTier.GOLD) {
            result = s * 0.10;
        } else if (tier == CustomerTier.SILVER && s > 500) {
            result = s * 0.05;
        } else if (s > 1000) {
            result = 25;
        } else {
            result = 0;
        }
        return BigDecimal.valueOf(result).setScale(2, RoundingMode.HALF_UP);
    }
}
