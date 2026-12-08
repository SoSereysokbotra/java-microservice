package dev.khmercraft.common.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void roundsHalfUpToTwoDecimalPlacesOnConstruction() {
        assertThat(Money.of("1.234").amount()).isEqualByComparingTo("1.23");
        assertThat(Money.of("1.235").amount()).isEqualByComparingTo("1.24");
        assertThat(Money.of("-1.235").amount()).isEqualByComparingTo("-1.24");
    }

    @Test
    void roundsAtEachArithmeticBoundary() {
        Money result = Money.of("1.00").multiply(new BigDecimal("0.005"));

        assertThat(result.amount()).isEqualByComparingTo("0.01");
    }

    @Test
    void addsAndSubtractsRoundedValues() {
        assertThat(Money.of("1.235").add(Money.of("2.345")).amount()).isEqualByComparingTo("3.59");
        assertThat(Money.of("5.00").subtract(Money.of("2.005")).amount()).isEqualByComparingTo("2.99");
    }

    @Test
    void dividesUsingHalfUpAtTwoDecimals() {
        assertThat(Money.of("1.00").divide(new BigDecimal("8")).amount()).isEqualByComparingTo("0.13");
    }

    @Test
    void comparesAndComparesEqualByMonetaryValue() {
        Money rounded = new Money(new BigDecimal("2.500"));

        assertThat(rounded).isEqualTo(Money.of("2.50"));
        assertThat(rounded.compareTo(Money.of("2.49"))).isPositive();
        assertThat(rounded.compareTo(Money.of("2.50"))).isZero();
    }

    @Test
    void rejectsNullAmountAndZeroDivisor() {
        assertThatNullPointerException().isThrownBy(() -> new Money(null));
        assertThatExceptionOfType(ArithmeticException.class)
                .isThrownBy(() -> Money.of("1.00").divide(BigDecimal.ZERO));
    }
}
