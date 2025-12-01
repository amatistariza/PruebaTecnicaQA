package com.bancolombia.evaluation.service;

import com.bancolombia.evaluation.exception.AccountValidationException;
import com.bancolombia.evaluation.model.Account;
import com.bancolombia.evaluation.model.AccountStatus;
import com.bancolombia.evaluation.model.AccountType;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests completos para AccountValidator con >80% de cobertura.
 * Incluye tests para: happy path, casos de error, casos de borde, y tests parametrizados.
 */
@DisplayName("AccountValidator - Tests Completos")
class AccountValidatorTest {

    private AccountValidator validator;

    @BeforeEach
    void setUp() {
        validator = new AccountValidator();
    }

    // ==================== VALIDACIÓN DE NÚMERO DE CUENTA ====================

    @Nested
    @DisplayName("Validación de número de cuenta")
    class AccountNumberValidation {

        @ParameterizedTest(name = "Debe aceptar número válido: {0}")
        @ValueSource(strings = {
            "1234567890",           // 10 dígitos (mínimo)
            "12345678901234",       // 14 dígitos (medio)
            "1234567890123456"      // 16 dígitos (máximo)
        })
        @DisplayName("Debe aceptar números de cuenta válidos")
        void shouldAcceptValidAccountNumbers(String accountNumber) {
            assertTrue(validator.isValidAccountNumber(accountNumber));
        }

        @ParameterizedTest(name = "Debe rechazar número inválido: {0}")
        @ValueSource(strings = {
            "123456789",            // 9 dígitos (menos del mínimo)
            "12345678901234567",    // 17 dígitos (más del máximo)
            "12345ABCDE",           // Con letras
            "1234 567890",          // Con espacios
            "1234-567890",          // Con guiones
            "1234.567890"           // Con puntos
        })
        @DisplayName("Debe rechazar números de cuenta inválidos")
        void shouldRejectInvalidAccountNumbers(String accountNumber) {
            assertFalse(validator.isValidAccountNumber(accountNumber));
        }

        @Test
        @DisplayName("Debe lanzar excepción cuando el número es null")
        void shouldThrowExceptionWhenAccountNumberIsNull() {
            AccountValidationException exception = assertThrows(
                AccountValidationException.class,
                () -> validator.isValidAccountNumber(null)
            );
            
            assertAll(
                () -> assertEquals("accountNumber", exception.getField()),
                () -> assertTrue(exception.getMessage().contains("nulo"))
            );
        }

        @Test
        @DisplayName("Debe lanzar excepción cuando el número está vacío")
        void shouldThrowExceptionWhenAccountNumberIsEmpty() {
            AccountValidationException exception = assertThrows(
                AccountValidationException.class,
                () -> validator.isValidAccountNumber("")
            );
            
            assertEquals("accountNumber", exception.getField());
        }

        @Test
        @DisplayName("Debe lanzar excepción cuando el número solo tiene espacios")
        void shouldThrowExceptionWhenAccountNumberIsOnlySpaces() {
            assertThrows(
                AccountValidationException.class,
                () -> validator.isValidAccountNumber("   ")
            );
        }
    }

    // ==================== VALIDACIÓN DE ID DE PROPIETARIO ====================

    @Nested
    @DisplayName("Validación de ID de propietario")
    class OwnerIdValidation {

        @ParameterizedTest(name = "ID válido: {0}")
        @ValueSource(strings = {
            "CC12345678",           // Formato estándar
            "CE1234567890",         // 10 dígitos
            "PA123456",             // 6 dígitos (mínimo)
            "TI1234567890"          // Tarjeta de identidad
        })
        @DisplayName("Debe aceptar IDs con formato correcto")
        void shouldAcceptValidOwnerIds(String ownerId) {
            assertTrue(validator.isValidOwnerId(ownerId));
        }

        @ParameterizedTest(name = "ID inválido: {0}")
        @ValueSource(strings = {
            "12345678",             // Sin prefijo de letras
            "CCABC",                // Con letras en lugar de números
            "cc12345678",           // Letras minúsculas
            "CC123",                // Menos de 6 dígitos
            "CC12345678901",        // Más de 10 dígitos
            "C12345678",            // Solo una letra
            "CCC12345678",          // Tres letras
            "CC-12345678",          // Con guión
            "CC 12345678"           // Con espacio
        })
        @DisplayName("Debe rechazar IDs con formato incorrecto")
        void shouldRejectInvalidOwnerIds(String ownerId) {
            assertFalse(validator.isValidOwnerId(ownerId));
        }

        @Test
        @DisplayName("Debe retornar false cuando el ID es null")
        void shouldReturnFalseWhenOwnerIdIsNull() {
            assertFalse(validator.isValidOwnerId(null));
        }

        @Test
        @DisplayName("Debe retornar false cuando el ID está vacío")
        void shouldReturnFalseWhenOwnerIdIsEmpty() {
            assertFalse(validator.isValidOwnerId(""));
        }

        @Test
        @DisplayName("Debe retornar false cuando el ID solo tiene espacios")
        void shouldReturnFalseWhenOwnerIdIsOnlySpaces() {
            assertFalse(validator.isValidOwnerId("   "));
        }
    }

    // ==================== VALIDACIÓN DE NOMBRE DE PROPIETARIO ====================

    @Nested
    @DisplayName("Validación de nombre de propietario")
    class OwnerNameValidation {

        @ParameterizedTest(name = "Nombre válido: {0}")
        @ValueSource(strings = {
            "Ana",                                  // 3 caracteres (mínimo)
            "Juan Pérez",                           // Con espacio
            "María José García López",              // Nombre completo
            "Jean-Paul Sartre",                     // Con guión
            "O'Brien"                               // Con apóstrofe
        })
        @DisplayName("Debe aceptar nombres válidos")
        void shouldAcceptValidOwnerNames(String ownerName) {
            assertTrue(validator.isValidOwnerName(ownerName));
        }

        @ParameterizedTest(name = "Nombre inválido: {0}")
        @ValueSource(strings = {
            "AB",                                   // Menos de 3 caracteres
            "Juan123",                              // Con números
            "María45García"                         // Con números en medio
        })
        @DisplayName("Debe rechazar nombres inválidos")
        void shouldRejectInvalidOwnerNames(String ownerName) {
            assertFalse(validator.isValidOwnerName(ownerName));
        }

        @Test
        @DisplayName("Debe rechazar nombre de más de 100 caracteres")
        void shouldRejectNameLongerThan100Characters() {
            String longName = "A".repeat(101);
            assertFalse(validator.isValidOwnerName(longName));
        }

        @Test
        @DisplayName("Debe aceptar nombre de exactamente 100 caracteres")
        void shouldAcceptNameOfExactly100Characters() {
            String maxLengthName = "A".repeat(100);
            assertTrue(validator.isValidOwnerName(maxLengthName));
        }

        @Test
        @DisplayName("Debe retornar false cuando el nombre es null")
        void shouldReturnFalseWhenOwnerNameIsNull() {
            assertFalse(validator.isValidOwnerName(null));
        }

        @Test
        @DisplayName("Debe retornar false cuando el nombre está vacío")
        void shouldReturnFalseWhenOwnerNameIsEmpty() {
            assertFalse(validator.isValidOwnerName(""));
        }

        @Test
        @DisplayName("Debe retornar false cuando el nombre solo tiene espacios")
        void shouldReturnFalseWhenOwnerNameIsOnlySpaces() {
            assertFalse(validator.isValidOwnerName("   "));
        }
    }

    // ==================== VALIDACIÓN DE SALDO INICIAL ====================

    @Nested
    @DisplayName("Validación de saldo inicial")
    class OpeningBalanceValidation {

        @Test
        @DisplayName("Debe aceptar saldo igual al mínimo (50,000)")
        void shouldAcceptMinimumBalance() {
            assertTrue(validator.isValidOpeningBalance(new BigDecimal("50000")));
        }

        @Test
        @DisplayName("Debe aceptar saldo mayor al mínimo")
        void shouldAcceptBalanceAboveMinimum() {
            assertTrue(validator.isValidOpeningBalance(new BigDecimal("100000")));
        }

        @Test
        @DisplayName("Debe aceptar saldo igual al máximo (500,000,000)")
        void shouldAcceptMaximumBalance() {
            assertTrue(validator.isValidOpeningBalance(new BigDecimal("500000000")));
        }

        @Test
        @DisplayName("Debe rechazar saldo menor al mínimo")
        void shouldRejectBalanceBelowMinimum() {
            assertFalse(validator.isValidOpeningBalance(new BigDecimal("49999")));
        }

        @Test
        @DisplayName("Debe rechazar saldo mayor al máximo")
        void shouldRejectBalanceAboveMaximum() {
            assertFalse(validator.isValidOpeningBalance(new BigDecimal("500000001")));
        }

        @Test
        @DisplayName("Debe lanzar excepción cuando el saldo es null")
        void shouldThrowExceptionWhenBalanceIsNull() {
            AccountValidationException exception = assertThrows(
                AccountValidationException.class,
                () -> validator.isValidOpeningBalance(null)
            );

            assertAll(
                () -> assertEquals("balance", exception.getField()),
                () -> assertTrue(exception.getMessage().contains("nulo"))
            );
        }

        @Test
        @DisplayName("Debe rechazar saldo cero")
        void shouldRejectZeroBalance() {
            assertFalse(validator.isValidOpeningBalance(BigDecimal.ZERO));
        }

        @Test
        @DisplayName("Debe rechazar saldo negativo")
        void shouldRejectNegativeBalance() {
            assertFalse(validator.isValidOpeningBalance(new BigDecimal("-1000")));
        }
    }

    // ==================== SALDO MÍNIMO POR TIPO DE CUENTA ====================

    @Nested
    @DisplayName("Saldo mínimo por tipo de cuenta")
    class MinimumBalanceByAccountType {

        @ParameterizedTest(name = "Tipo {0} requiere saldo mínimo de {1}")
        @CsvSource({
            "SAVINGS, 50000",
            "CHECKING, 50000",
            "BUSINESS, 1000000",
            "PREMIUM, 5000000"
        })
        @DisplayName("Debe retornar el saldo mínimo correcto por tipo de cuenta")
        void shouldReturnCorrectMinimumBalanceForAccountType(String typeName, String expectedBalance) {
            AccountType type = AccountType.valueOf(typeName);
            BigDecimal expected = new BigDecimal(expectedBalance);
            
            BigDecimal result = validator.getMinimumBalanceForAccountType(type);
            
            assertEquals(expected, result);
        }

        @Test
        @DisplayName("Debe lanzar excepción cuando el tipo de cuenta es null")
        void shouldThrowExceptionWhenAccountTypeIsNull() {
            AccountValidationException exception = assertThrows(
                AccountValidationException.class,
                () -> validator.getMinimumBalanceForAccountType(null)
            );

            assertAll(
                () -> assertEquals("accountType", exception.getField()),
                () -> assertTrue(exception.getMessage().contains("nulo"))
            );
        }
    }

    // ==================== VALIDACIÓN DE OPERACIONES ====================

    @Nested
    @DisplayName("Validación de operaciones en cuenta")
    class OperationsValidation {

        @Test
        @DisplayName("Debe permitir operaciones en cuenta ACTIVE")
        void shouldAllowOperationsOnActiveAccount() {
            Account account = createAccount(AccountStatus.ACTIVE);
            assertTrue(validator.canPerformOperations(account));
        }

        @Test
        @DisplayName("Debe rechazar operaciones en cuenta INACTIVE")
        void shouldRejectOperationsOnInactiveAccount() {
            Account account = createAccount(AccountStatus.INACTIVE);
            assertFalse(validator.canPerformOperations(account));
        }

        @Test
        @DisplayName("Debe rechazar operaciones en cuenta BLOCKED")
        void shouldRejectOperationsOnBlockedAccount() {
            Account account = createAccount(AccountStatus.BLOCKED);
            assertFalse(validator.canPerformOperations(account));
        }

        @Test
        @DisplayName("Debe rechazar operaciones en cuenta CLOSED")
        void shouldRejectOperationsOnClosedAccount() {
            Account account = createAccount(AccountStatus.CLOSED);
            assertFalse(validator.canPerformOperations(account));
        }

        @Test
        @DisplayName("Debe lanzar excepción cuando la cuenta es null")
        void shouldThrowExceptionWhenAccountIsNull() {
            AccountValidationException exception = assertThrows(
                AccountValidationException.class,
                () -> validator.canPerformOperations(null)
            );

            assertEquals("account", exception.getField());
        }

        private Account createAccount(AccountStatus status) {
            Account account = new Account();
            account.setStatus(status);
            return account;
        }
    }

    // ==================== VALIDACIÓN COMPLETA PARA CREACIÓN ====================

    @Nested
    @DisplayName("Validación completa para creación de cuenta")
    class CompleteAccountValidation {

        @Test
        @DisplayName("Debe aceptar cuenta válida con todos los datos correctos")
        void shouldAcceptValidAccountForCreation() {
            Account account = new Account(
                "1234567890",
                "Juan Pérez",
                "CC12345678",
                new BigDecimal("100000"),
                AccountType.SAVINGS
            );

            assertDoesNotThrow(() -> validator.validateForCreation(account));
        }

        @Test
        @DisplayName("Debe rechazar cuenta null")
        void shouldRejectNullAccount() {
            AccountValidationException exception = assertThrows(
                AccountValidationException.class,
                () -> validator.validateForCreation(null)
            );

            assertEquals("account", exception.getField());
        }

        @Test
        @DisplayName("Debe rechazar cuenta con número inválido")
        void shouldRejectAccountWithInvalidNumber() {
            Account account = createValidAccount();
            account.setAccountNumber("123");  // Muy corto

            AccountValidationException exception = assertThrows(
                AccountValidationException.class,
                () -> validator.validateForCreation(account)
            );

            assertEquals("accountNumber", exception.getField());
        }

        @Test
        @DisplayName("Debe rechazar cuenta con ID de propietario inválido")
        void shouldRejectAccountWithInvalidOwnerId() {
            Account account = createValidAccount();
            account.setOwnerId("12345678");  // Sin prefijo de letras

            AccountValidationException exception = assertThrows(
                AccountValidationException.class,
                () -> validator.validateForCreation(account)
            );

            assertEquals("ownerId", exception.getField());
        }

        @Test
        @DisplayName("Debe rechazar cuenta con nombre de propietario inválido")
        void shouldRejectAccountWithInvalidOwnerName() {
            Account account = createValidAccount();
            account.setOwnerName("J1");  // Muy corto y con número

            AccountValidationException exception = assertThrows(
                AccountValidationException.class,
                () -> validator.validateForCreation(account)
            );

            assertEquals("ownerName", exception.getField());
        }

        @Test
        @DisplayName("Debe rechazar cuenta con tipo null")
        void shouldRejectAccountWithNullType() {
            Account account = createValidAccount();
            account.setType(null);

            AccountValidationException exception = assertThrows(
                AccountValidationException.class,
                () -> validator.validateForCreation(account)
            );

            assertEquals("accountType", exception.getField());
        }

        @Test
        @DisplayName("Debe rechazar cuenta BUSINESS con saldo insuficiente")
        void shouldRejectBusinessAccountWithInsufficientBalance() {
            Account account = createValidAccount();
            account.setType(AccountType.BUSINESS);
            account.setBalance(new BigDecimal("500000"));  // Menos de 1,000,000

            AccountValidationException exception = assertThrows(
                AccountValidationException.class,
                () -> validator.validateForCreation(account)
            );

            assertTrue(exception.getMessage().contains("mínimo requerido"));
        }

        @Test
        @DisplayName("Debe rechazar cuenta PREMIUM con saldo insuficiente")
        void shouldRejectPremiumAccountWithInsufficientBalance() {
            Account account = createValidAccount();
            account.setType(AccountType.PREMIUM);
            account.setBalance(new BigDecimal("1000000"));  // Menos de 5,000,000

            assertThrows(
                AccountValidationException.class,
                () -> validator.validateForCreation(account)
            );
        }

        @Test
        @DisplayName("Debe rechazar cuenta con saldo mayor al máximo permitido")
        void shouldRejectAccountWithBalanceAboveMaximum() {
            Account account = createValidAccount();
            account.setBalance(new BigDecimal("600000000"));  // Mayor a 500,000,000

            assertThrows(
                AccountValidationException.class,
                () -> validator.validateForCreation(account)
            );
        }

        @Test
        @DisplayName("Debe rechazar cuenta con saldo null")
        void shouldRejectAccountWithNullBalance() {
            Account account = createValidAccount();
            account.setBalance(null);

            assertThrows(
                AccountValidationException.class,
                () -> validator.validateForCreation(account)
            );
        }

        private Account createValidAccount() {
            return new Account(
                "1234567890",
                "Juan Pérez",
                "CC12345678",
                new BigDecimal("100000"),
                AccountType.SAVINGS
            );
        }
    }

    // ==================== CÁLCULO DE CUENTAS ADICIONALES PERMITIDAS ====================

    @Nested
    @DisplayName("Cálculo de cuentas adicionales permitidas")
    class AdditionalAccountsCalculation {

        @Test
        @DisplayName("Cliente empresarial con 0 cuentas puede tener 10 adicionales")
        void businessClientWithZeroAccountsCanHaveTenMore() {
            int result = validator.calculateAllowedAdditionalAccounts(true, 0);
            assertEquals(10, result);
        }

        @Test
        @DisplayName("Cliente empresarial con 5 cuentas puede tener 5 adicionales")
        void businessClientWithFiveAccountsCanHaveFiveMore() {
            int result = validator.calculateAllowedAdditionalAccounts(true, 5);
            assertEquals(5, result);
        }

        @Test
        @DisplayName("Cliente empresarial con 10 cuentas no puede tener más")
        void businessClientWithTenAccountsCannotHaveMore() {
            int result = validator.calculateAllowedAdditionalAccounts(true, 10);
            assertEquals(0, result);
        }

        @Test
        @DisplayName("Cliente empresarial con más de 10 cuentas retorna 0")
        void businessClientWithMoreThanTenAccountsReturnsZero() {
            int result = validator.calculateAllowedAdditionalAccounts(true, 15);
            assertEquals(0, result);
        }

        @Test
        @DisplayName("Cliente regular con 0 cuentas puede tener 5 adicionales")
        void regularClientWithZeroAccountsCanHaveFive() {
            int result = validator.calculateAllowedAdditionalAccounts(false, 0);
            assertEquals(5, result);
        }

        @Test
        @DisplayName("Cliente regular con 3 cuentas puede tener 2 adicionales")
        void regularClientWithThreeAccountsCanHaveTwo() {
            int result = validator.calculateAllowedAdditionalAccounts(false, 3);
            assertEquals(2, result);
        }

        @Test
        @DisplayName("Cliente regular con 5 cuentas no puede tener más")
        void regularClientWithFiveAccountsCannotHaveMore() {
            int result = validator.calculateAllowedAdditionalAccounts(false, 5);
            assertEquals(0, result);
        }

        @Test
        @DisplayName("Debe lanzar excepción con conteo negativo")
        void shouldThrowExceptionWithNegativeCount() {
            IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> validator.calculateAllowedAdditionalAccounts(false, -1)
            );

            assertTrue(exception.getMessage().contains("negativo"));
        }
    }

    // ==================== VERIFICACIÓN DE MISMO PROPIETARIO ====================

    @Nested
    @DisplayName("Verificación de mismo propietario")
    class SameOwnerVerification {

        @Test
        @DisplayName("Debe retornar true cuando ambas cuentas tienen el mismo ownerId")
        void shouldReturnTrueWhenBothAccountsHaveSameOwnerId() {
            Account account1 = createAccountWithOwnerId("CC12345678");
            Account account2 = createAccountWithOwnerId("CC12345678");

            assertTrue(validator.belongToSameOwner(account1, account2));
        }

        @Test
        @DisplayName("Debe retornar false cuando las cuentas tienen diferente ownerId")
        void shouldReturnFalseWhenAccountsHaveDifferentOwnerId() {
            Account account1 = createAccountWithOwnerId("CC12345678");
            Account account2 = createAccountWithOwnerId("CC87654321");

            assertFalse(validator.belongToSameOwner(account1, account2));
        }

        @Test
        @DisplayName("Debe retornar false cuando la primera cuenta es null")
        void shouldReturnFalseWhenFirstAccountIsNull() {
            Account account2 = createAccountWithOwnerId("CC12345678");
            assertFalse(validator.belongToSameOwner(null, account2));
        }

        @Test
        @DisplayName("Debe retornar false cuando la segunda cuenta es null")
        void shouldReturnFalseWhenSecondAccountIsNull() {
            Account account1 = createAccountWithOwnerId("CC12345678");
            assertFalse(validator.belongToSameOwner(account1, null));
        }

        @Test
        @DisplayName("Debe retornar false cuando ambas cuentas son null")
        void shouldReturnFalseWhenBothAccountsAreNull() {
            assertFalse(validator.belongToSameOwner(null, null));
        }

        @Test
        @DisplayName("Debe retornar false cuando el ownerId de la primera cuenta es null")
        void shouldReturnFalseWhenFirstAccountOwnerIdIsNull() {
            Account account1 = createAccountWithOwnerId(null);
            Account account2 = createAccountWithOwnerId("CC12345678");

            assertFalse(validator.belongToSameOwner(account1, account2));
        }

        @Test
        @DisplayName("Debe retornar false cuando el ownerId de la segunda cuenta es null")
        void shouldReturnFalseWhenSecondAccountOwnerIdIsNull() {
            Account account1 = createAccountWithOwnerId("CC12345678");
            Account account2 = createAccountWithOwnerId(null);

            assertFalse(validator.belongToSameOwner(account1, account2));
        }

        @Test
        @DisplayName("Debe retornar false cuando ambos ownerIds son null")
        void shouldReturnFalseWhenBothOwnerIdsAreNull() {
            Account account1 = createAccountWithOwnerId(null);
            Account account2 = createAccountWithOwnerId(null);

            assertFalse(validator.belongToSameOwner(account1, account2));
        }

        private Account createAccountWithOwnerId(String ownerId) {
            Account account = new Account();
            account.setOwnerId(ownerId);
            account.setAccountNumber("1234567890");
            return account;
        }
    }
}
