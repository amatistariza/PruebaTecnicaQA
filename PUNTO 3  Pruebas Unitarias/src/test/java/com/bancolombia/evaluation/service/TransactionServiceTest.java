package com.bancolombia.evaluation.service;

import com.bancolombia.evaluation.exception.*;
import com.bancolombia.evaluation.external.AuditService;
import com.bancolombia.evaluation.external.NotificationService;
import com.bancolombia.evaluation.model.*;
import com.bancolombia.evaluation.repository.AccountRepository;
import com.bancolombia.evaluation.repository.TransactionRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Tests completos para TransactionService con >80% de cobertura.
 * Incluye mocking, tests parametrizados, verificación de interacciones y ArgumentCaptor.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TransactionService - Tests Completos")
class TransactionServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private NotificationService notificationService;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private TransactionService transactionService;

    private Account createActiveAccount(String accountNumber, BigDecimal balance) {
        Account account = new Account();
        account.setAccountNumber(accountNumber);
        account.setBalance(balance);
        account.setStatus(AccountStatus.ACTIVE);
        account.setType(AccountType.SAVINGS);
        account.setOwnerName("Test Owner");
        account.setOwnerId("CC12345678");
        return account;
    }

    // ==================== TESTS DE DEPÓSITO ====================

    @Nested
    @DisplayName("Proceso de Depósito")
    class DepositTests {

        @Test
        @DisplayName("Debe procesar depósito exitosamente con cuenta activa")
        void shouldProcessDepositSuccessfully() {
            // Arrange
            String accountNumber = "1234567890";
            BigDecimal amount = new BigDecimal("100000");
            BigDecimal initialBalance = new BigDecimal("500000");
            BigDecimal expectedBalance = new BigDecimal("600000");
            Account account = createActiveAccount(accountNumber, initialBalance);

            when(accountRepository.findByAccountNumber(accountNumber))
                .thenReturn(Optional.of(account));
            when(auditService.logOperationStart(anyString(), anyString(), anyMap()))
                .thenReturn("AUDIT-123");
            when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(invocation -> {
                    Transaction t = invocation.getArgument(0);
                    t.setTransactionId("TXN-001");
                    return t;
                });
            when(accountRepository.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            // Act
            Transaction result = transactionService.processDeposit(
                accountNumber, amount, "Depósito de prueba");

            // Assert
            assertAll(
                () -> assertNotNull(result),
                () -> assertEquals(TransactionType.DEPOSIT, result.getType()),
                () -> assertEquals(TransactionStatus.COMPLETED, result.getStatus()),
                () -> assertEquals(amount, result.getAmount()),
                () -> assertEquals(accountNumber, result.getTargetAccountNumber())
            );

            // Verificar que el saldo se actualizó correctamente
            ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);
            verify(accountRepository).save(accountCaptor.capture());
            assertEquals(expectedBalance, accountCaptor.getValue().getBalance());

            // Verificar todas las interacciones
            verify(accountRepository).findByAccountNumber(accountNumber);
            verify(transactionRepository).save(any(Transaction.class));
            verify(notificationService).notifyTransactionCompleted(any(Transaction.class));
            verify(auditService).logOperationStart(eq("DEPOSIT"), eq(accountNumber), anyMap());
            verify(auditService).logBalanceChange(eq(accountNumber), eq(initialBalance), 
                eq(expectedBalance), anyString());
            verify(auditService).logOperationSuccess(eq("AUDIT-123"), anyString());
        }

        @Test
        @DisplayName("Debe lanzar AccountNotFoundException cuando la cuenta no existe")
        void shouldThrowExceptionWhenAccountNotFound() {
            // Arrange
            String accountNumber = "9999999999";
            when(accountRepository.findByAccountNumber(accountNumber))
                .thenReturn(Optional.empty());

            // Act & Assert
            AccountNotFoundException exception = assertThrows(
                AccountNotFoundException.class,
                () -> transactionService.processDeposit(
                    accountNumber, new BigDecimal("100000"), "Test")
            );

            assertTrue(exception.getMessage().contains(accountNumber));
            verify(transactionRepository, never()).save(any());
            verify(accountRepository, never()).save(any());
        }

        @Test
        @DisplayName("Debe lanzar excepción cuando la cuenta está bloqueada")
        void shouldThrowExceptionWhenAccountIsBlocked() {
            // Arrange
            Account account = createActiveAccount("1234567890", new BigDecimal("500000"));
            account.setStatus(AccountStatus.BLOCKED);
            
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(account));

            // Act & Assert
            TransactionNotAllowedException exception = assertThrows(
                TransactionNotAllowedException.class,
                () -> transactionService.processDeposit(
                    "1234567890", new BigDecimal("100000"), "Test")
            );

            assertTrue(exception.getMessage().contains("BLOCKED"));
            verify(transactionRepository, never()).save(any());
        }



        @Test
        @DisplayName("Debe lanzar excepción cuando el monto es null")
        void shouldThrowExceptionWhenAmountIsNull() {
            assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.processDeposit("1234567890", null, "Test")
            );
        }

        @Test
        @DisplayName("Debe rechazar depósito menor al mínimo (1,000)")
        void shouldRejectDepositBelowMinimum() {
            assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.processDeposit(
                    "1234567890", new BigDecimal("999"), "Test")
            );
        }

        @Test
        @DisplayName("Debe rechazar depósito mayor al máximo (100,000,000)")
        void shouldRejectDepositAboveMaximum() {
            assertThrows(
                LimitExceededException.class,
                () -> transactionService.processDeposit(
                    "1234567890", new BigDecimal("100000001"), "Test")
            );
        }

        @Test
        @DisplayName("Debe registrar fallo en auditoría cuando ocurre error")
        void shouldLogAuditFailureWhenExceptionOccurs() {
            // Arrange
            Account account = createActiveAccount("1234567890", new BigDecimal("500000"));
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(account));
            when(auditService.logOperationStart(anyString(), anyString(), anyMap()))
                .thenReturn("AUDIT-123");
            when(accountRepository.save(any(Account.class)))
                .thenThrow(new RuntimeException("Database error"));

            // Act & Assert
            assertThrows(
                RuntimeException.class,
                () -> transactionService.processDeposit(
                    "1234567890", new BigDecimal("100000"), "Test")
            );

            verify(auditService).logOperationFailure(
                eq("AUDIT-123"), eq("PROCESSING_ERROR"), anyString());
        }

        @Test
        @DisplayName("Debe verificar el orden correcto de operaciones")
        void shouldVerifyCorrectOrderOfOperations() {
            // Arrange
            Account account = createActiveAccount("1234567890", new BigDecimal("500000"));
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(account));
            when(auditService.logOperationStart(anyString(), anyString(), anyMap()))
                .thenReturn("AUDIT-123");
            when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(inv -> {
                    Transaction t = inv.getArgument(0);
                    t.setTransactionId("TXN-001");
                    return t;
                });

            // Act
            transactionService.processDeposit("1234567890", new BigDecimal("100000"), "Test");

            // Assert - Verificar orden con InOrder
            InOrder inOrder = inOrder(auditService, accountRepository, transactionRepository, notificationService);
            inOrder.verify(auditService).logOperationStart(anyString(), anyString(), anyMap());
            inOrder.verify(accountRepository).save(any(Account.class));
            inOrder.verify(transactionRepository).save(any(Transaction.class));
            inOrder.verify(auditService).logBalanceChange(anyString(), any(), any(), anyString());
            inOrder.verify(auditService).logOperationSuccess(anyString(), anyString());
            inOrder.verify(notificationService).notifyTransactionCompleted(any());
        }
    }

    // ==================== TESTS DE RETIRO ====================

    @Nested
    @DisplayName("Proceso de Retiro")
    class WithdrawalTests {

        @Test
        @DisplayName("Debe procesar retiro exitosamente con saldo suficiente")
        void shouldProcessWithdrawalSuccessfully() {
            // Arrange
            String accountNumber = "1234567890";
            BigDecimal amount = new BigDecimal("100000");
            BigDecimal initialBalance = new BigDecimal("500000");
            BigDecimal expectedBalance = new BigDecimal("400000");
            Account account = createActiveAccount(accountNumber, initialBalance);

            when(accountRepository.findByAccountNumber(accountNumber))
                .thenReturn(Optional.of(account));
            when(auditService.logOperationStart(anyString(), anyString(), anyMap()))
                .thenReturn("AUDIT-123");
            when(transactionRepository.countTodayTransactionsByAccount(accountNumber))
                .thenReturn(0);
            when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(invocation -> {
                    Transaction t = invocation.getArgument(0);
                    t.setTransactionId("TXN-001");
                    return t;
                });
            when(accountRepository.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

            // Act
            Transaction result = transactionService.processWithdrawal(
                accountNumber, amount, "Retiro de prueba");

            // Assert
            assertAll(
                () -> assertNotNull(result),
                () -> assertEquals(TransactionType.WITHDRAWAL, result.getType()),
                () -> assertEquals(TransactionStatus.COMPLETED, result.getStatus()),
                () -> assertEquals(amount, result.getAmount()),
                () -> assertEquals(accountNumber, result.getSourceAccountNumber())
            );

            // Verificar saldo actualizado
            ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);
            verify(accountRepository).save(accountCaptor.capture());
            assertEquals(expectedBalance, accountCaptor.getValue().getBalance());
        }

        @Test
        @DisplayName("Debe lanzar InsufficientFundsException cuando no hay saldo suficiente")
        void shouldThrowExceptionWhenInsufficientFunds() {
            // Arrange
            Account account = createActiveAccount("1234567890", new BigDecimal("50000"));
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(account));
            when(transactionRepository.countTodayTransactionsByAccount(anyString()))
                .thenReturn(0);

            // Act & Assert
            InsufficientFundsException exception = assertThrows(
                InsufficientFundsException.class,
                () -> transactionService.processWithdrawal(
                    "1234567890", new BigDecimal("100000"), "Test")
            );

            assertNotNull(exception);
            verify(transactionRepository, never()).save(any());
        }

        @Test
        @DisplayName("Debe rechazar retiro cuando se alcanza límite diario de transacciones")
        void shouldRejectWithdrawalWhenDailyLimitReached() {
            // Arrange
            Account account = createActiveAccount("1234567890", new BigDecimal("500000"));
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(account));
            when(transactionRepository.countTodayTransactionsByAccount(anyString()))
                .thenReturn(50);  // Máximo alcanzado

            // Act & Assert
            TransactionNotAllowedException exception = assertThrows(
                TransactionNotAllowedException.class,
                () -> transactionService.processWithdrawal(
                    "1234567890", new BigDecimal("100000"), "Test")
            );

            assertTrue(exception.getMessage().contains("límite diario"));
            verify(transactionRepository, never()).save(any());
        }

        @Test
        @DisplayName("Debe permitir retiro cuando hay exactamente 49 transacciones")
        void shouldAllowWithdrawalWhenBelowDailyLimit() {
            // Arrange
            Account account = createActiveAccount("1234567890", new BigDecimal("500000"));
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(account));
            when(transactionRepository.countTodayTransactionsByAccount(anyString()))
                .thenReturn(49);  // Una menos del máximo
            when(auditService.logOperationStart(anyString(), anyString(), anyMap()))
                .thenReturn("AUDIT-123");
            when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(inv -> inv.getArgument(0));

            // Act & Assert
            assertDoesNotThrow(() -> transactionService.processWithdrawal(
                "1234567890", new BigDecimal("100000"), "Test"));

            verify(transactionRepository).save(any(Transaction.class));
        }

        @Test
        @DisplayName("Debe rechazar retiro de cuenta inactiva")
        void shouldRejectWithdrawalFromInactiveAccount() {
            // Arrange
            Account account = createActiveAccount("1234567890", new BigDecimal("500000"));
            account.setStatus(AccountStatus.INACTIVE);
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(account));

            // Act & Assert
            assertThrows(
                TransactionNotAllowedException.class,
                () -> transactionService.processWithdrawal(
                    "1234567890", new BigDecimal("100000"), "Test")
            );
        }

        @ParameterizedTest(name = "Debe rechazar monto: {0}")
        @ValueSource(strings = {"0", "-100", "999", "100000001"})
        @DisplayName("Debe rechazar montos inválidos")
        void shouldRejectInvalidAmounts(String amountStr) {
            BigDecimal amount = new BigDecimal(amountStr);
            
            assertThrows(
                Exception.class,
                () -> transactionService.processWithdrawal("1234567890", amount, "Test")
            );
        }
    }

    // ==================== TESTS DE HISTORIAL DE TRANSACCIONES ====================

    @Nested
    @DisplayName("Historial de Transacciones")
    class TransactionHistoryTests {

        @Test
        @DisplayName("Debe retornar historial de transacciones con fechas válidas")
        void shouldReturnTransactionHistory() {
            // Arrange
            String accountNumber = "1234567890";
            LocalDateTime startDate = LocalDateTime.now().minusDays(7);
            LocalDateTime endDate = LocalDateTime.now();
            List<Transaction> expectedTransactions = Arrays.asList(
                createTransaction("TXN-001", TransactionType.DEPOSIT),
                createTransaction("TXN-002", TransactionType.WITHDRAWAL)
            );

            when(accountRepository.existsByAccountNumber(accountNumber))
                .thenReturn(true);
            when(transactionRepository.findByAccountAndDateRange(
                accountNumber, startDate, endDate))
                .thenReturn(expectedTransactions);

            // Act
            List<Transaction> result = transactionService.getTransactionHistory(
                accountNumber, startDate, endDate);

            // Assert
            assertAll(
                () -> assertNotNull(result),
                () -> assertEquals(2, result.size()),
                () -> assertEquals("TXN-001", result.get(0).getTransactionId())
            );

            verify(accountRepository).existsByAccountNumber(accountNumber);
            verify(transactionRepository).findByAccountAndDateRange(
                accountNumber, startDate, endDate);
        }



        @Test
        @DisplayName("Debe lanzar excepción cuando la cuenta no existe")
        void shouldThrowExceptionWhenAccountDoesNotExist() {
            // Arrange
            when(accountRepository.existsByAccountNumber(anyString()))
                .thenReturn(false);

            // Act & Assert
            assertThrows(
                AccountNotFoundException.class,
                () -> transactionService.getTransactionHistory(
                    "9999999999", LocalDateTime.now().minusDays(7), LocalDateTime.now())
            );
        }

        @Test
        @DisplayName("Debe lanzar excepción cuando fecha inicial es posterior a fecha final")
        void shouldThrowExceptionWhenStartDateIsAfterEndDate() {
            // Arrange
            String accountNumber = "1234567890";
            LocalDateTime startDate = LocalDateTime.now();
            LocalDateTime endDate = LocalDateTime.now().minusDays(7);

            when(accountRepository.existsByAccountNumber(accountNumber))
                .thenReturn(true);

            // Act & Assert
            IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.getTransactionHistory(
                    accountNumber, startDate, endDate)
            );

            assertTrue(exception.getMessage().contains("fecha inicial"));
        }

        private Transaction createTransaction(String id, TransactionType type) {
            Transaction transaction = new Transaction();
            transaction.setTransactionId(id);
            transaction.setType(type);
            transaction.setAmount(new BigDecimal("100000"));
            transaction.setStatus(TransactionStatus.COMPLETED);
            return transaction;
        }
    }

    // ==================== TESTS DE CANCELACIÓN ====================

    @Nested
    @DisplayName("Cancelación de Transacciones")
    class CancelTransactionTests {

        @Test
        @DisplayName("Debe cancelar transacción pendiente exitosamente")
        void shouldCancelPendingTransaction() {
            // Arrange
            Transaction transaction = new Transaction();
            transaction.setTransactionId("TXN-001");
            transaction.setStatus(TransactionStatus.PENDING);
            transaction.setAmount(new BigDecimal("100000"));

            when(transactionRepository.findById("TXN-001"))
                .thenReturn(Optional.of(transaction));
            when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(inv -> inv.getArgument(0));

            // Act
            Transaction result = transactionService.cancelTransaction("TXN-001");

            // Assert
            assertAll(
                () -> assertNotNull(result),
                () -> assertEquals(TransactionStatus.CANCELLED, result.getStatus())
            );

            ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionRepository).save(captor.capture());
            assertEquals(TransactionStatus.CANCELLED, captor.getValue().getStatus());
        }

        @Test
        @DisplayName("Debe lanzar excepción cuando la transacción no existe")
        void shouldThrowExceptionWhenTransactionNotFound() {
            // Arrange
            when(transactionRepository.findById(anyString()))
                .thenReturn(Optional.empty());

            // Act & Assert
            BankingException exception = assertThrows(
                BankingException.class,
                () -> transactionService.cancelTransaction("TXN-999")
            );

            assertTrue(exception.getMessage().contains("no encontrada"));
        }

        @ParameterizedTest(name = "No debe cancelar transacción con estado: {0}")
        @EnumSource(value = TransactionStatus.class, 
                    names = {"COMPLETED", "CANCELLED", "PROCESSING", "FAILED", "REVERSED"})
        @DisplayName("Debe rechazar cancelación de transacciones no pendientes")
        void shouldRejectCancellationOfNonPendingTransactions(TransactionStatus status) {
            // Arrange
            Transaction transaction = new Transaction();
            transaction.setTransactionId("TXN-001");
            transaction.setStatus(status);

            when(transactionRepository.findById(anyString()))
                .thenReturn(Optional.of(transaction));

            // Act & Assert
            assertThrows(
                TransactionNotAllowedException.class,
                () -> transactionService.cancelTransaction("TXN-001")
            );

            verify(transactionRepository, never()).save(any());
        }
    }

    // ==================== TESTS DE CÁLCULO DE TOTALES ====================

    @Nested
    @DisplayName("Cálculo de Totales por Tipo")
    class CalculateTotalByTypeTests {

        @Test
        @DisplayName("Debe calcular total de depósitos correctamente")
        void shouldCalculateTotalDepositsCorrectly() {
            // Arrange
            String accountNumber = "1234567890";
            LocalDateTime startDate = LocalDateTime.now().minusDays(30);
            LocalDateTime endDate = LocalDateTime.now();

            List<Transaction> transactions = Arrays.asList(
                createCompletedTransaction(TransactionType.DEPOSIT, "100000"),
                createCompletedTransaction(TransactionType.DEPOSIT, "200000"),
                createCompletedTransaction(TransactionType.WITHDRAWAL, "50000"),  // No debe contar
                createPendingTransaction(TransactionType.DEPOSIT, "300000")        // No debe contar
            );

            when(accountRepository.existsByAccountNumber(accountNumber))
                .thenReturn(true);
            when(transactionRepository.findByAccountAndDateRange(
                accountNumber, startDate, endDate))
                .thenReturn(transactions);

            // Act
            BigDecimal result = transactionService.calculateTotalByType(
                accountNumber, TransactionType.DEPOSIT, startDate, endDate);

            // Assert
            assertEquals(new BigDecimal("300000"), result);
        }

        @Test
        @DisplayName("Debe retornar cero cuando no hay transacciones del tipo")
        void shouldReturnZeroWhenNoTransactionsOfType() {
            // Arrange
            String accountNumber = "1234567890";
            LocalDateTime startDate = LocalDateTime.now().minusDays(30);
            LocalDateTime endDate = LocalDateTime.now();

            when(accountRepository.existsByAccountNumber(accountNumber))
                .thenReturn(true);
            when(transactionRepository.findByAccountAndDateRange(
                accountNumber, startDate, endDate))
                .thenReturn(Collections.emptyList());

            // Act
            BigDecimal result = transactionService.calculateTotalByType(
                accountNumber, TransactionType.DEPOSIT, startDate, endDate);

            // Assert
            assertEquals(BigDecimal.ZERO, result);
        }

        @Test
        @DisplayName("Debe calcular total de retiros correctamente")
        void shouldCalculateTotalWithdrawalsCorrectly() {
            // Arrange
            String accountNumber = "1234567890";
            LocalDateTime startDate = LocalDateTime.now().minusDays(7);
            LocalDateTime endDate = LocalDateTime.now();

            List<Transaction> transactions = Arrays.asList(
                createCompletedTransaction(TransactionType.WITHDRAWAL, "50000"),
                createCompletedTransaction(TransactionType.WITHDRAWAL, "75000")
            );

            when(accountRepository.existsByAccountNumber(accountNumber))
                .thenReturn(true);
            when(transactionRepository.findByAccountAndDateRange(
                accountNumber, startDate, endDate))
                .thenReturn(transactions);

            // Act
            BigDecimal result = transactionService.calculateTotalByType(
                accountNumber, TransactionType.WITHDRAWAL, startDate, endDate);

            // Assert
            assertEquals(new BigDecimal("125000"), result);
        }

        private Transaction createCompletedTransaction(TransactionType type, String amount) {
            Transaction transaction = new Transaction();
            transaction.setType(type);
            transaction.setAmount(new BigDecimal(amount));
            transaction.setStatus(TransactionStatus.COMPLETED);
            return transaction;
        }

        private Transaction createPendingTransaction(TransactionType type, String amount) {
            Transaction transaction = new Transaction();
            transaction.setType(type);
            transaction.setAmount(new BigDecimal(amount));
            transaction.setStatus(TransactionStatus.PENDING);
            return transaction;
        }
    }

    // ==================== TESTS PARAMETRIZADOS ====================

    @Nested
    @DisplayName("Tests Parametrizados - Validación de Montos")
    class ParameterizedAmountValidationTests {

        static Stream<Arguments> validAmounts() {
            return Stream.of(
                Arguments.of(new BigDecimal("1000"), "Mínimo válido"),
                Arguments.of(new BigDecimal("50000"), "Monto medio"),
                Arguments.of(new BigDecimal("100000000"), "Máximo válido")
            );
        }

        static Stream<Arguments> invalidAmounts() {
            return Stream.of(
                Arguments.of(new BigDecimal("999"), "Menor al mínimo"),
                Arguments.of(new BigDecimal("100000001"), "Mayor al máximo"),
                Arguments.of(BigDecimal.ZERO, "Cero"),
                Arguments.of(new BigDecimal("-1000"), "Negativo")
            );
        }

        @ParameterizedTest(name = "{1}: {0}")
        @MethodSource("validAmounts")
        @DisplayName("Debe aceptar montos válidos para depósito")
        void shouldAcceptValidAmountsForDeposit(BigDecimal amount, String description) {
            // Arrange
            Account account = createActiveAccount("1234567890", new BigDecimal("500000"));
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(account));
            when(auditService.logOperationStart(anyString(), anyString(), anyMap()))
                .thenReturn("AUDIT-123");
            when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(inv -> inv.getArgument(0));

            // Act & Assert
            assertDoesNotThrow(() -> transactionService.processDeposit(
                "1234567890", amount, "Test"));
        }

        @ParameterizedTest(name = "{1}: {0}")
        @MethodSource("invalidAmounts")
        @DisplayName("Debe rechazar montos inválidos para depósito")
        void shouldRejectInvalidAmountsForDeposit(BigDecimal amount, String description) {
            // Act & Assert
            assertThrows(
                Exception.class,
                () -> transactionService.processDeposit("1234567890", amount, "Test")
            );
        }
    }
}
