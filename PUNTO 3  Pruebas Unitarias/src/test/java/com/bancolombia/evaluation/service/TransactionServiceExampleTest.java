package com.bancolombia.evaluation.service;

import com.bancolombia.evaluation.exception.AccountNotFoundException;
import com.bancolombia.evaluation.exception.InsufficientFundsException;
import com.bancolombia.evaluation.external.AuditService;
import com.bancolombia.evaluation.external.NotificationService;
import com.bancolombia.evaluation.model.*;
import com.bancolombia.evaluation.repository.AccountRepository;
import com.bancolombia.evaluation.repository.TransactionRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * EJEMPLO DE TEST CON MOCKITO PARA REFERENCIA DEL CANDIDATO
 * 
 * Este archivo muestra técnicas de Mockito para tests con dependencias.
 * El candidato debe completar los tests faltantes.
 * 
 * Este ejemplo cubre aproximadamente el 15% de los tests necesarios
 * para TransactionService.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TransactionService - Tests de Ejemplo con Mockito")
class TransactionServiceExampleTest {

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

    // ==================== EJEMPLO: Setup de datos de prueba ====================

    private Account createActiveAccount(String accountNumber, BigDecimal balance) {
        Account account = new Account();
        account.setAccountNumber(accountNumber);
        account.setBalance(balance);
        account.setStatus(AccountStatus.ACTIVE);
        account.setType(AccountType.SAVINGS);
        return account;
    }

    // ==================== EJEMPLO: Test básico con mock ====================

    @Nested
    @DisplayName("Proceso de Depósito")
    class DepositTests {

        @Test
        @DisplayName("Debe procesar depósito exitosamente cuando la cuenta existe y está activa")
        void shouldProcessDepositSuccessfully() {
            // Arrange
            String accountNumber = "1234567890";
            BigDecimal amount = new BigDecimal("100000");
            BigDecimal initialBalance = new BigDecimal("500000");
            Account account = createActiveAccount(accountNumber, initialBalance);

            // Configurar mocks
            when(accountRepository.findByAccountNumber(accountNumber))
                .thenReturn(Optional.of(account));
            when(auditService.logOperationStart(anyString(), anyString(), anyMap()))
                .thenReturn("AUDIT-123");
            when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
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
                () -> assertEquals(amount, result.getAmount())
            );

            // Verificar interacciones
            verify(accountRepository).findByAccountNumber(accountNumber);
            verify(accountRepository).save(any(Account.class));
            verify(transactionRepository).save(any(Transaction.class));
            verify(notificationService).notifyTransactionCompleted(any(Transaction.class));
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

            // Verificar que NO se guardó nada
            verify(transactionRepository, never()).save(any());
        }

        // TODO: El candidato debe agregar tests para:
        // - Cuenta bloqueada
        // - Cuenta inactiva
        // - Monto inválido (null, negativo, muy pequeño)
        // - Error en auditService
    }

    // ==================== EJEMPLO: Verificación de interacciones ====================

    @Nested
    @DisplayName("Verificación de interacciones con servicios externos")
    class InteractionVerificationTests {

        @Test
        @DisplayName("Debe registrar auditoría antes y después del depósito")
        void shouldLogAuditBeforeAndAfterDeposit() {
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
            transactionService.processDeposit("1234567890", 
                new BigDecimal("100000"), "Test");

            // Assert - Verificar orden de llamadas
            InOrder inOrder = inOrder(auditService);
            inOrder.verify(auditService).logOperationStart(
                eq("DEPOSIT"), eq("1234567890"), anyMap());
            inOrder.verify(auditService).logBalanceChange(
                anyString(), any(BigDecimal.class), any(BigDecimal.class), anyString());
            inOrder.verify(auditService).logOperationSuccess(eq("AUDIT-123"), anyString());
        }

        // TODO: El candidato debe agregar tests para verificar:
        // - Que se notifica al usuario después del depósito
        // - Que se registra el fallo en auditoría cuando hay error
        // - El orden correcto de las operaciones
    }

    // ==================== EJEMPLO: ArgumentCaptor ====================

    @Test
    @DisplayName("Debe actualizar el saldo correctamente después del depósito")
    void shouldUpdateBalanceCorrectlyAfterDeposit() {
        // Arrange
        BigDecimal initialBalance = new BigDecimal("500000");
        BigDecimal depositAmount = new BigDecimal("100000");
        BigDecimal expectedFinalBalance = new BigDecimal("600000");

        Account account = createActiveAccount("1234567890", initialBalance);
        
        when(accountRepository.findByAccountNumber(anyString()))
            .thenReturn(Optional.of(account));
        when(auditService.logOperationStart(anyString(), anyString(), anyMap()))
            .thenReturn("AUDIT-123");
        when(transactionRepository.save(any(Transaction.class)))
            .thenAnswer(inv -> inv.getArgument(0));

        // Capturar el argumento guardado
        ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);

        // Act
        transactionService.processDeposit("1234567890", depositAmount, "Test");

        // Assert
        verify(accountRepository).save(accountCaptor.capture());
        Account savedAccount = accountCaptor.getValue();
        
        assertEquals(expectedFinalBalance, savedAccount.getBalance());
    }

    // ==================== NOTA PARA EL CANDIDATO ====================
    /*
     * Este archivo es solo un EJEMPLO de cómo usar Mockito.
     * 
     * TAREAS PENDIENTES PARA TransactionService:
     * 1. Tests completos para processDeposit
     * 2. Tests completos para processWithdrawal
     * 3. Tests para getTransactionHistory
     * 4. Tests para cancelTransaction
     * 5. Tests para calculateTotalByType
     * 
     * TÉCNICAS A DEMOSTRAR:
     * - @Mock y @InjectMocks
     * - when/thenReturn y when/thenThrow
     * - verify con times(), never(), atLeastOnce()
     * - InOrder para verificar secuencia
     * - ArgumentCaptor para capturar argumentos
     * - ArgumentMatchers (any(), eq(), anyString(), etc.)
     * - doThrow/doReturn para métodos void
     * 
     * RECUERDE:
     * - Cada test debe ser independiente
     * - Use @BeforeEach para setup común
     * - Nombre sus tests descriptivamente
     * - Verifique tanto el resultado como las interacciones
     */
}
