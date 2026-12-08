package dev.khmercraft.common.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** USD monetary amount rounded to the legacy two-decimal boundary (BR-01). */
public record Money(BigDecimal amount) implements Comparable<Money> {

    private static final int SCALE = 2;

    public Money {
        Objects.requireNonNull(amount, "amount must not be null");
        amount = amount.setScale(SCALE, RoundingMode.HALF_UP);
    }

    public static Money of(String amount) {
        return new Money(new BigDecimal(Objects.requireNonNull(amount, "amount must not be null")));
    }

    public Money add(Money other) {
        Objects.requireNonNull(other, "other must not be null");
        return new Money(amount.add(other.amount));
    }

    public Money subtract(Money other) {
        Objects.requireNonNull(other, "other must not be null");
        return new Money(amount.subtract(other.amount));
    }

    public Money multiply(BigDecimal multiplier) {
        Objects.requireNonNull(multiplier, "multiplier must not be null");
        return new Money(amount.multiply(multiplier));
    }

    public Money divide(BigDecimal divisor) {
        Objects.requireNonNull(divisor, "divisor must not be null");
        return new Money(amount.divide(divisor, SCALE, RoundingMode.HALF_UP));
    }

    @Override
    public int compareTo(Money other) {
        Objects.requireNonNull(other, "other must not be null");
        return amount.compareTo(other.amount);
    }
}
