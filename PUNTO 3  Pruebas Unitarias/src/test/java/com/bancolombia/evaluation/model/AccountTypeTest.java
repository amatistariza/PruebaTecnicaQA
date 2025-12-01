package com.bancolombia.evaluation.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests para el enum AccountType.
 * Valida que los tipos de cuenta retornen las tasas de interés y descripciones correctas.
 */
@DisplayName("AccountType - Tests")
class AccountTypeTest {

    @ParameterizedTest(name = "{0} debe tener descripción: {1}")
    @CsvSource({
        "SAVINGS, 'Cuenta de Ahorros'",
        "CHECKING, 'Cuenta Corriente'",
        "BUSINESS, 'Cuenta Empresarial'",
        "PREMIUM, 'Cuenta Premium'"
    })
    @DisplayName("Debe retornar la descripción correcta para cada tipo de cuenta")
    void shouldReturnCorrectDescriptionForEachAccountType(AccountType type, String expectedDescription) {
        assertEquals(expectedDescription, type.getDescription());
    }

    @ParameterizedTest(name = "{0} debe tener tasa de interés: {1}")
    @CsvSource({
        "SAVINGS, 0.01",
        "CHECKING, 0.0",
        "BUSINESS, 0.005",
        "PREMIUM, 0.02"
    })
    @DisplayName("Debe retornar la tasa de interés correcta para cada tipo de cuenta")
    void shouldReturnCorrectInterestRateForEachAccountType(AccountType type, double expectedRate) {
        assertEquals(expectedRate, type.getInterestRate(), 0.0001);
    }

    @Test
    @DisplayName("SAVINGS debe tener interés de 1%")
    void savingsAccountShouldHaveOnePercentInterest() {
        assertEquals(0.01, AccountType.SAVINGS.getInterestRate());
    }

    @Test
    @DisplayName("CHECKING debe tener interés de 0%")
    void checkingAccountShouldHaveZeroInterest() {
        assertEquals(0.0, AccountType.CHECKING.getInterestRate());
    }

    @Test
    @DisplayName("BUSINESS debe tener interés de 0.5%")
    void businessAccountShouldHaveHalfPercentInterest() {
        assertEquals(0.005, AccountType.BUSINESS.getInterestRate());
    }

    @Test
    @DisplayName("PREMIUM debe tener interés de 2%")
    void premiumAccountShouldHaveTwoPercentInterest() {
        assertEquals(0.02, AccountType.PREMIUM.getInterestRate());
    }

    @Test
    @DisplayName("Debe haber exactamente 4 tipos de cuenta")
    void shouldHaveExactlyFourAccountTypes() {
        AccountType[] types = AccountType.values();
        assertEquals(4, types.length);
    }

    @Test
    @DisplayName("PREMIUM debe tener la tasa de interés más alta")
    void premiumShouldHaveHighestInterestRate() {
        double maxRate = 0.0;
        for (AccountType type : AccountType.values()) {
            if (type.getInterestRate() > maxRate) {
                maxRate = type.getInterestRate();
            }
        }
        assertEquals(AccountType.PREMIUM.getInterestRate(), maxRate);
    }

    @Test
    @DisplayName("CHECKING debe tener la tasa de interés más baja")
    void checkingShouldHaveLowestInterestRate() {
        double minRate = Double.MAX_VALUE;
        for (AccountType type : AccountType.values()) {
            if (type.getInterestRate() < minRate) {
                minRate = type.getInterestRate();
            }
        }
        assertEquals(AccountType.CHECKING.getInterestRate(), minRate);
    }

    @Test
    @DisplayName("Todos los tipos deben tener descripción no nula y no vacía")
    void allTypesShouldHaveNonNullNonEmptyDescription() {
        for (AccountType type : AccountType.values()) {
            assertNotNull(type.getDescription());
            assertFalse(type.getDescription().isEmpty());
        }
    }

    @Test
    @DisplayName("Todas las descripciones deben contener la palabra 'Cuenta'")
    void allDescriptionsShouldContainWordCuenta() {
        for (AccountType type : AccountType.values()) {
            assertTrue(type.getDescription().contains("Cuenta"));
        }
    }
}
