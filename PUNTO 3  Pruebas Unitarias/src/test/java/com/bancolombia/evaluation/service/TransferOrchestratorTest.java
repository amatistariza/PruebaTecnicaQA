package com.bancolombia.evaluation.service;

import com.bancolombia.evaluation.exception.*;
import com.bancolombia.evaluation.external.AuditService;
import com.bancolombia.evaluation.external.FraudDetectionService;
import com.bancolombia.evaluation.external.NotificationService;
import com.bancolombia.evaluation.model.*;
import com.bancolombia.evaluation.repository.AccountRepository;
import com.bancolombia.evaluation.repository.TransactionRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@DisplayName("TransferOrchestrator - Tests Expertos")
class TransferOrchestratorTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private FraudDetectionService fraudDetectionService;

    @Mock
    private NotificationService notificationService;

    @Mock
    private AuditService auditService;

    @Mock
    private AccountValidator accountValidator;

    @InjectMocks
    private TransferOrchestrator transferOrchestrator;

    private Account sourceAccount;
    private Account targetAccount;
    private TransferRequest transferRequest;
    private AutoCloseable mocks;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);

        sourceAccount = new Account();
        sourceAccount.setAccountNumber("1111111111");
        sourceAccount.setBalance(BigDecimal.valueOf(500000));
        sourceAccount.setStatus(AccountStatus.ACTIVE);
        sourceAccount.setType(AccountType.SAVINGS);

        targetAccount = new Account();
        targetAccount.setAccountNumber("2222222222");
        targetAccount.setBalance(BigDecimal.valueOf(100000));
        targetAccount.setStatus(AccountStatus.ACTIVE);
        targetAccount.setType(AccountType.CHECKING);

        transferRequest = new TransferRequest();
        transferRequest.setSourceAccountNumber("1111111111");
        transferRequest.setTargetAccountNumber("2222222222");
        transferRequest.setAmount(BigDecimal.valueOf(50000));
        transferRequest.setTransferType(TransferType.SAME_BANK);
        transferRequest.setDescription("Test transfer");
    }

    @AfterEach
    void tearDown() throws Exception {
        if (mocks != null) {
            mocks.close();
        }
    }

    @Nested
    @DisplayName("Transferencia Exitosa - Happy Path")
    class SuccessfulTransferTests {

        @Test
        @DisplayName("Debe ejecutar transferencia completa exitosamente")
        void shouldExecuteTransferSuccessfully() {
            // Arrange
            setupSuccessfulTransferMocks();

            // Act
            TransferResult result = transferOrchestrator.executeTransfer(transferRequest);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.isSuccessful()).isTrue();
            assertThat(result.getTransferId()).isEqualTo("TRX-123");
            assertThat(result.getTransferredAmount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
            assertThat(result.getFee()).isEqualByComparingTo(TransferType.SAME_BANK.getFee());

            verify(accountRepository).findByAccountNumber("1111111111");
            verify(accountRepository).findByAccountNumber("2222222222");
            verify(accountRepository, times(2)).save(any(Account.class));
            verify(transactionRepository).save(any(Transaction.class));
        }

        @Test
        @DisplayName("Debe verificar el orden correcto de todas las operaciones")
        void shouldFollowCorrectOperationOrder() {
            // Arrange
            setupSuccessfulTransferMocks();

            // Act
            transferOrchestrator.executeTransfer(transferRequest);

            // Assert - Verificar orden estricto
            InOrder inOrder = inOrder(accountRepository, accountValidator, fraudDetectionService,
                auditService, transactionRepository, notificationService);

            inOrder.verify(accountRepository).findByAccountNumber("1111111111");
            inOrder.verify(accountRepository).findByAccountNumber("2222222222");
            inOrder.verify(accountValidator).canPerformOperations(sourceAccount);
            inOrder.verify(accountValidator).canPerformOperations(targetAccount);
            inOrder.verify(fraudDetectionService).validateTransfer(transferRequest);
            inOrder.verify(auditService).logOperationStart(eq("TRANSFER"), anyString(), anyMap());
            inOrder.verify(accountRepository).save(sourceAccount); // Débito
            inOrder.verify(accountRepository).save(targetAccount); // Crédito
            inOrder.verify(transactionRepository).save(any());
            inOrder.verify(auditService).logBalanceChange(eq("1111111111"), any(), any(), anyString());
            inOrder.verify(auditService).logBalanceChange(eq("2222222222"), any(), any(), anyString());
            inOrder.verify(auditService).logOperationSuccess(anyString(), anyString());
            inOrder.verify(notificationService).sendPushNotification(
                eq("1111111111"),
                eq("Transferencia enviada"),
                contains("Has enviado")
            );
            inOrder.verify(notificationService).sendPushNotification(
                eq("2222222222"),
                eq("Transferencia recibida"),
                contains("Has recibido")
            );
        }

        @Test
        @DisplayName("Debe actualizar correctamente los saldos de ambas cuentas")
        void shouldUpdateBalancesCorrectly() {
            // Arrange
            setupSuccessfulTransferMocks();
            ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);

            // Act
            transferOrchestrator.executeTransfer(transferRequest);

            // Assert
            verify(accountRepository, times(2)).save(accountCaptor.capture());
            
            List<Account> savedAccounts = accountCaptor.getAllValues();
            Account savedSource = savedAccounts.get(0);
            Account savedTarget = savedAccounts.get(1);

            BigDecimal expectedSourceBalance = BigDecimal.valueOf(500000)
                .subtract(BigDecimal.valueOf(50000))
                .subtract(TransferType.SAME_BANK.getFee());
            
            assertThat(savedSource.getBalance()).isEqualByComparingTo(expectedSourceBalance);
            assertThat(savedTarget.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(150000));
        }

        @Test
        @DisplayName("Debe capturar metadata completa en auditoría")
        void shouldCaptureCompleteAuditMetadata() {
            // Arrange
            setupSuccessfulTransferMocks();
            ArgumentCaptor<Map<String, Object>> metadataCaptor = ArgumentCaptor.forClass(Map.class);

            // Act
            transferOrchestrator.executeTransfer(transferRequest);

            // Assert
            verify(auditService).logOperationStart(eq("TRANSFER"), anyString(), metadataCaptor.capture());
            
            Map<String, Object> metadata = metadataCaptor.getValue();
            assertThat(metadata).containsKeys("sourceAccount", "targetAccount", "amount", 
                "transferType", "fraudRiskScore");
            assertThat(metadata.get("amount")).isEqualTo(transferRequest.getAmount());
        }

        @Test
        @DisplayName("Debe enviar notificaciones a ambas cuentas")
        void shouldSendNotificationsToBothAccounts() {
            // Arrange
            setupSuccessfulTransferMocks();

            // Act
            transferOrchestrator.executeTransfer(transferRequest);

            // Assert
            verify(notificationService, times(2)).sendPushNotification(anyString(), anyString(), anyString());
            verify(notificationService).sendPushNotification(
                eq("1111111111"), eq("Transferencia enviada"), anyString());
            verify(notificationService).sendPushNotification(
                eq("2222222222"), eq("Transferencia recibida"), anyString());
        }
    }

    @Nested
    @DisplayName("Validaciones de Request")
    class RequestValidationTests {

        @Test
        @DisplayName("Debe rechazar request nulo")
        void shouldRejectNullRequest() {
            assertThatThrownBy(() -> transferOrchestrator.executeTransfer(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("requerida");
        }

        @Test
        @DisplayName("Debe rechazar cuenta origen nula")
        void shouldRejectNullSourceAccount() {
            transferRequest.setSourceAccountNumber(null);

            assertThatThrownBy(() -> transferOrchestrator.executeTransfer(transferRequest))
                .isInstanceOf(AccountValidationException.class)
                .hasMessageContaining("origen");
        }



        @ParameterizedTest
        @CsvSource({"0", "-1", "-100"})
        @DisplayName("Debe rechazar montos inválidos")
        void shouldRejectInvalidAmounts(String amount) {
            transferRequest.setAmount(new BigDecimal(amount));

            assertThatThrownBy(() -> transferOrchestrator.executeTransfer(transferRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("mayor a cero");
        }

        @Test
        @DisplayName("Debe rechazar tipo de transferencia nulo")
        void shouldRejectNullTransferType() {
            transferRequest.setTransferType(null);

            assertThatThrownBy(() -> transferOrchestrator.executeTransfer(transferRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("tipo de transferencia");
        }
    }

    @Nested
    @DisplayName("Validaciones de Cuenta")
    class AccountValidationTests {

        @Test
        @DisplayName("Debe rechazar transferencia cuando cuenta origen no existe")
        void shouldRejectWhenSourceAccountNotFound() {
            // Arrange
            when(accountRepository.findByAccountNumber("1111111111"))
                .thenReturn(Optional.empty());

            // Act & Assert
            assertThatThrownBy(() -> transferOrchestrator.executeTransfer(transferRequest))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessageContaining("origen");
        }

        @Test
        @DisplayName("Debe rechazar transferencia cuando cuenta destino no existe")
        void shouldRejectWhenTargetAccountNotFound() {
            // Arrange
            when(accountRepository.findByAccountNumber("1111111111"))
                .thenReturn(Optional.of(sourceAccount));
            when(accountRepository.findByAccountNumber("2222222222"))
                .thenReturn(Optional.empty());

            // Act & Assert
            assertThatThrownBy(() -> transferOrchestrator.executeTransfer(transferRequest))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessageContaining("destino");
        }

        @Test
        @DisplayName("Debe rechazar transferencia a la misma cuenta")
        void shouldRejectTransferToSameAccount() {
            // Arrange
            transferRequest.setTargetAccountNumber("1111111111");
            when(accountRepository.findByAccountNumber("1111111111"))
                .thenReturn(Optional.of(sourceAccount));

            // Act & Assert
            assertThatThrownBy(() -> transferOrchestrator.executeTransfer(transferRequest))
                .isInstanceOf(TransactionNotAllowedException.class)
                .hasMessageContaining("misma cuenta");
        }

        @Test
        @DisplayName("Debe rechazar cuando cuenta origen no puede operar")
        void shouldRejectWhenSourceCannotOperate() {
            // Arrange
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(sourceAccount), Optional.of(targetAccount));
            when(accountValidator.canPerformOperations(sourceAccount)).thenReturn(false);

            // Act & Assert
            assertThatThrownBy(() -> transferOrchestrator.executeTransfer(transferRequest))
                .isInstanceOf(TransactionNotAllowedException.class)
                .hasMessageContaining("origen no puede realizar operaciones");
        }

        @Test
        @DisplayName("Debe rechazar cuando cuenta destino no puede operar")
        void shouldRejectWhenTargetCannotOperate() {
            // Arrange
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(sourceAccount), Optional.of(targetAccount));
            when(accountValidator.canPerformOperations(sourceAccount)).thenReturn(true);
            when(accountValidator.canPerformOperations(targetAccount)).thenReturn(false);

            // Act & Assert
            assertThatThrownBy(() -> transferOrchestrator.executeTransfer(transferRequest))
                .isInstanceOf(TransactionNotAllowedException.class)
                .hasMessageContaining("destino no puede recibir");
        }
    }

    @Nested
    @DisplayName("Validación de Fondos y Límites")
    class FundsAndLimitsValidationTests {

        @Test
        @DisplayName("Debe rechazar transferencia con fondos insuficientes")
        void shouldRejectInsufficientFunds() {
            // Arrange
            sourceAccount.setBalance(BigDecimal.valueOf(1000));
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(sourceAccount), Optional.of(targetAccount));
            when(accountValidator.canPerformOperations(any())).thenReturn(true);

            // Act & Assert
            assertThatThrownBy(() -> transferOrchestrator.executeTransfer(transferRequest))
                .isInstanceOf(InsufficientFundsException.class);
        }

        @Test
        @DisplayName("Debe considerar comisión al validar fondos")
        void shouldConsiderFeeWhenValidatingFunds() {
            // Arrange
            BigDecimal exactAmount = transferRequest.getAmount()
                .add(TransferType.SAME_BANK.getFee())
                .subtract(BigDecimal.ONE);
            sourceAccount.setBalance(exactAmount);
            
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(sourceAccount), Optional.of(targetAccount));
            when(accountValidator.canPerformOperations(any())).thenReturn(true);

            // Act & Assert
            assertThatThrownBy(() -> transferOrchestrator.executeTransfer(transferRequest))
                .isInstanceOf(InsufficientFundsException.class);
        }

        @ParameterizedTest
        @EnumSource(TransferType.class)
        @DisplayName("Debe validar límites según tipo de transferencia")
        void shouldValidateLimitsByTransferType(TransferType type) {
            // Arrange
            transferRequest.setTransferType(type);
            transferRequest.setAmount(type.getMaxAmount().add(BigDecimal.ONE));
            // Balance debe cubrir monto + comisión para pasar validación de fondos antes de límites
            BigDecimal totalRequired = type.getMaxAmount().add(BigDecimal.ONE).add(type.getFee());
            sourceAccount.setBalance(totalRequired.add(BigDecimal.valueOf(1000)));
            
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(sourceAccount), Optional.of(targetAccount));
            when(accountValidator.canPerformOperations(any())).thenReturn(true);

            // Act & Assert
            assertThatThrownBy(() -> transferOrchestrator.executeTransfer(transferRequest))
                .isInstanceOf(LimitExceededException.class);
        }
    }

    @Nested
    @DisplayName("Validación de Fraude")
    class FraudValidationTests {

        @Test
        @DisplayName("Debe rechazar transferencia cuando falla validación de fraude")
        void shouldRejectWhenFraudValidationFails() {
            // Arrange
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(sourceAccount), Optional.of(targetAccount));
            when(accountValidator.canPerformOperations(any())).thenReturn(true);
            when(fraudDetectionService.validateTransfer(transferRequest)).thenReturn(false);
            when(fraudDetectionService.evaluateTransactionRisk(anyString(), any()))
                .thenReturn(85);

            // Act
            TransferResult result = transferOrchestrator.executeTransfer(transferRequest);

            // Assert
            assertThat(result.isSuccessful()).isFalse();
            assertThat(result.getErrorCode()).isEqualTo("FRAUD_DETECTED");
            verify(fraudDetectionService).reportSuspiciousActivity(anyString(), contains("Score: 85"));
            verify(transactionRepository, never()).save(any());
        }

        @Test
        @DisplayName("Debe manejar timeout en verificación de fraude")
        void shouldHandleFraudCheckTimeout() {
            // Arrange
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(sourceAccount), Optional.of(targetAccount));
            when(accountValidator.canPerformOperations(any())).thenReturn(true);
            when(fraudDetectionService.validateTransfer(any()))
                .thenAnswer(invocation -> {
                    Thread.sleep(6000); // Más que el timeout
                    return true;
                });

            // Act
            TransferResult result = transferOrchestrator.executeTransfer(transferRequest);

            // Assert
            assertThat(result.isSuccessful()).isFalse();
            assertThat(result.getErrorCode()).isEqualTo("FRAUD_CHECK_TIMEOUT");
        }
    }

    @Nested
    @DisplayName("Rollback y Compensación")
    class RollbackTests {

        @Test
        @DisplayName("Debe ejecutar rollback cuando falla después del débito")
        void shouldRollbackWhenFailsAfterDebit() {
            // Arrange
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(sourceAccount), Optional.of(targetAccount));
            when(accountValidator.canPerformOperations(any())).thenReturn(true);
            when(fraudDetectionService.validateTransfer(any())).thenReturn(true);
            when(auditService.logOperationStart(anyString(), anyString(), anyMap()))
                .thenReturn("AUDIT-123");
            
            // Primera llamada save() exitosa (débito), segunda falla (crédito)
            when(accountRepository.save(any()))
                .thenReturn(sourceAccount)
                .thenThrow(new RuntimeException("Database error"));
            
            when(auditService.logOperationStart(eq("ROLLBACK"), anyString(), anyMap()))
                .thenReturn("ROLLBACK-123");

            // Act & Assert
            assertThatThrownBy(() -> transferOrchestrator.executeTransfer(transferRequest))
                .isInstanceOf(BankingException.class);

            // Verify rollback was attempted
            verify(auditService).logOperationStart(eq("ROLLBACK"), anyString(), anyMap());
            verify(auditService).logOperationFailure(eq("ROLLBACK-123"), eq("ROLLBACK_FAILED"), anyString());
        }

        @Test
        @DisplayName("Debe restaurar balance original en rollback")
        void shouldRestoreOriginalBalanceOnRollback() {
            // Arrange
            BigDecimal originalBalance = sourceAccount.getBalance();
            setupMocksForRollback();
            ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);

            // Act
            assertThatThrownBy(() -> transferOrchestrator.executeTransfer(transferRequest))
                .isInstanceOf(RuntimeException.class);

            // Assert - La cuenta fue guardada 3 veces: débito, intento crédito, rollback
            verify(accountRepository, atLeast(2)).save(accountCaptor.capture());
            
            // El último guardado debe ser el rollback con balance original
            Account restoredAccount = accountCaptor.getAllValues().get(
                accountCaptor.getAllValues().size() - 1);
            assertThat(restoredAccount.getBalance()).isEqualByComparingTo(originalBalance);
        }

        @Test
        @DisplayName("Debe notificar cuando falla el rollback")
        void shouldNotifyWhenRollbackFails() {
            // Arrange
            setupMocksForRollback();
            // Hacer que el rollback también falle
            when(accountRepository.save(any()))
                .thenReturn(sourceAccount) // débito
                .thenThrow(new RuntimeException("Credit failed")) // crédito falla
                .thenThrow(new RuntimeException("Rollback failed")); // rollback falla

            // Act
            assertThatThrownBy(() -> transferOrchestrator.executeTransfer(transferRequest))
                .isInstanceOf(RuntimeException.class);

            // Assert
            verify(notificationService).sendEmail(
                eq("operations@bank.com"),
                eq("ALERTA CRÍTICA: Rollback fallido"),
                eq("Transferencia fallida con rollback incompleto. Cuenta origen: 1111111111, Cuenta destino: 2222222222")
            );
        }
    }

    @Nested
    @DisplayName("Transferencias en Lote")
    class BatchTransferTests {

        @Test
        @DisplayName("Debe procesar múltiples transferencias exitosas")
        void shouldProcessMultipleSuccessfulTransfers() {
            // Arrange
            List<TransferRequest> requests = createMultipleTransferRequests(3);
            setupSuccessfulTransferMocks();

            // Act
            Map<TransferRequest, TransferResult> results = 
                transferOrchestrator.executeBatchTransfer(requests);

            // Assert
            assertThat(results).hasSize(3);
            assertThat(results.values()).allMatch(TransferResult::isSuccessful);
            verify(transactionRepository, times(3)).save(any());
        }

        @Test
        @DisplayName("Debe procesar lote con algunas transferencias fallidas")
        void shouldProcessBatchWithSomeFailures() {
            // Arrange
            List<TransferRequest> requests = createMultipleTransferRequests(3);
            
            // Primera y tercera exitosas, segunda falla
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(sourceAccount), Optional.of(targetAccount))
                .thenReturn(Optional.empty()) // Segunda falla
                .thenReturn(Optional.of(sourceAccount), Optional.of(targetAccount));
            
            when(accountValidator.canPerformOperations(any())).thenReturn(true);
            when(fraudDetectionService.validateTransfer(any())).thenReturn(true);
            when(auditService.logOperationStart(anyString(), anyString(), anyMap()))
                .thenReturn("AUDIT-1", "AUDIT-2", "AUDIT-3");
            when(accountRepository.save(any())).thenReturn(sourceAccount, targetAccount);
            when(transactionRepository.save(any())).thenReturn(createTransaction());

            // Act
            Map<TransferRequest, TransferResult> results = 
                transferOrchestrator.executeBatchTransfer(requests);

            // Assert
            assertThat(results).hasSize(3);
            long successCount = results.values().stream()
                .filter(TransferResult::isSuccessful).count();
            assertThat(successCount).isEqualTo(2);
        }

        @Test
        @DisplayName("Debe rechazar lote vacío")
        void shouldRejectEmptyBatch() {
            assertThatThrownBy(() -> transferOrchestrator.executeBatchTransfer(new ArrayList<>()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("vacía");
        }

        @Test
        @DisplayName("Debe rechazar lote con más de 100 transferencias")
        void shouldRejectOversizedBatch() {
            // Arrange
            List<TransferRequest> requests = createMultipleTransferRequests(101);

            // Act & Assert
            assertThatThrownBy(() -> transferOrchestrator.executeBatchTransfer(requests))
                .isInstanceOf(LimitExceededException.class);
        }

        @Test
        @DisplayName("Debe mantener el orden de resultados")
        void shouldMaintainResultsOrder() {
            // Arrange
            List<TransferRequest> requests = createMultipleTransferRequests(3);
            requests.get(0).setAmount(BigDecimal.valueOf(1000));
            requests.get(1).setAmount(BigDecimal.valueOf(2000));
            requests.get(2).setAmount(BigDecimal.valueOf(3000));
            
            setupSuccessfulTransferMocks();

            // Act
            Map<TransferRequest, TransferResult> results = 
                transferOrchestrator.executeBatchTransfer(requests);

            // Assert
            List<TransferRequest> resultKeys = new ArrayList<>(results.keySet());
            assertThat(resultKeys.get(0).getAmount()).isEqualByComparingTo(BigDecimal.valueOf(1000));
            assertThat(resultKeys.get(1).getAmount()).isEqualByComparingTo(BigDecimal.valueOf(2000));
            assertThat(resultKeys.get(2).getAmount()).isEqualByComparingTo(BigDecimal.valueOf(3000));
        }
    }

    @Nested
    @DisplayName("Transferencias Programadas")
    class ScheduledTransferTests {

        @Test
        @DisplayName("Debe programar transferencia exitosamente")
        void shouldScheduleTransferSuccessfully() {
            // Arrange
            LocalDateTime futureDate = LocalDateTime.now().plusDays(1);
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(sourceAccount), Optional.of(targetAccount));
            
            Transaction scheduled = new Transaction();
            scheduled.setTransactionId("SCHEDULED-123");
            when(transactionRepository.save(any())).thenReturn(scheduled);

            // Act
            String scheduledId = transferOrchestrator.scheduleTransfer(transferRequest, futureDate);

            // Assert
            assertThat(scheduledId).isEqualTo("SCHEDULED-123");
            verify(transactionRepository).save(argThat(tx -> 
                tx.getStatus() == TransactionStatus.PENDING
            ));
        }

        @Test
        @DisplayName("Debe rechazar programación en el pasado")
        void shouldRejectSchedulingInPast() {
            // Arrange
            LocalDateTime pastDate = LocalDateTime.now().minusDays(1);

            // Act & Assert
            assertThatThrownBy(() -> transferOrchestrator.scheduleTransfer(transferRequest, pastDate))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("futuro");
        }

        @Test
        @DisplayName("Debe rechazar programación con más de 6 meses")
        void shouldRejectSchedulingTooFarInFuture() {
            // Arrange
            LocalDateTime tooFarFuture = LocalDateTime.now().plusMonths(7);

            // Act & Assert
            assertThatThrownBy(() -> transferOrchestrator.scheduleTransfer(transferRequest, tooFarFuture))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("6 meses");
        }

        @Test
        @DisplayName("Debe cancelar transferencia programada exitosamente")
        void shouldCancelScheduledTransferSuccessfully() {
            // Arrange
            Transaction scheduled = new Transaction();
            scheduled.setTransactionId("SCHEDULED-123");
            scheduled.setStatus(TransactionStatus.PENDING);
            
            when(transactionRepository.findById("SCHEDULED-123"))
                .thenReturn(Optional.of(scheduled));
            when(transactionRepository.save(any())).thenReturn(scheduled);

            // Act
            boolean cancelled = transferOrchestrator.cancelScheduledTransfer("SCHEDULED-123");

            // Assert
            assertThat(cancelled).isTrue();
            verify(transactionRepository).save(argThat(tx -> 
                tx.getStatus() == TransactionStatus.CANCELLED
            ));
        }

        @Test
        @DisplayName("Debe rechazar cancelación de transferencia no pendiente")
        void shouldRejectCancellationOfNonPendingTransfer() {
            // Arrange
            Transaction completed = new Transaction();
            completed.setStatus(TransactionStatus.COMPLETED);
            
            when(transactionRepository.findById(anyString()))
                .thenReturn(Optional.of(completed));

            // Act & Assert
            assertThatThrownBy(() -> transferOrchestrator.cancelScheduledTransfer("TRX-123"))
                .isInstanceOf(TransactionNotAllowedException.class)
                .hasMessageContaining("pendientes");
        }
    }

    @Nested
    @DisplayName("Consultas y Utilidades")
    class QueryAndUtilityTests {

        @Test
        @DisplayName("Debe obtener estado de transferencia")
        void shouldGetTransferStatus() {
            // Arrange
            Transaction transaction = new Transaction();
            transaction.setStatus(TransactionStatus.COMPLETED);
            
            when(transactionRepository.findById("TRX-123"))
                .thenReturn(Optional.of(transaction));

            // Act
            TransactionStatus status = transferOrchestrator.getTransferStatus("TRX-123");

            // Assert
            assertThat(status).isEqualTo(TransactionStatus.COMPLETED);
        }

        @Test
        @DisplayName("Debe lanzar excepción cuando transferencia no existe")
        void shouldThrowWhenTransferNotFound() {
            // Arrange
            when(transactionRepository.findById(anyString())).thenReturn(Optional.empty());

            // Act & Assert
            assertThatThrownBy(() -> transferOrchestrator.getTransferStatus("TRX-999"))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("no encontrada");
        }

        @ParameterizedTest
        @MethodSource("provideFeeCalculationData")
        @DisplayName("Debe calcular comisión correctamente según tipo")
        void shouldCalculateFeeCorrectly(TransferType type, BigDecimal amount, 
                                        BigDecimal expectedFee) {
            // Act
            BigDecimal fee = transferOrchestrator.estimateFee(amount, type);

            // Assert
            assertThat(fee).isGreaterThanOrEqualTo(expectedFee);
        }

        static Stream<Arguments> provideFeeCalculationData() {
            return Stream.of(
                Arguments.of(TransferType.SAME_BANK, BigDecimal.valueOf(100000), BigDecimal.ZERO),
                Arguments.of(TransferType.OTHER_BANK, BigDecimal.valueOf(100000), BigDecimal.valueOf(5000)),
                Arguments.of(TransferType.INTERNATIONAL, BigDecimal.valueOf(100000), BigDecimal.valueOf(1000))
            );
        }

        @Test
        @DisplayName("Debe calcular comisión internacional con porcentaje adicional")
        void shouldCalculateInternationalFeeWithPercentage() {
            // Arrange
            BigDecimal amount = BigDecimal.valueOf(1000000);
            TransferType type = TransferType.INTERNATIONAL;

            // Act
            BigDecimal fee = transferOrchestrator.estimateFee(amount, type);

            // Assert
            BigDecimal baseFee = type.getFee();
            BigDecimal percentageFee = amount.multiply(new BigDecimal("0.005"));
            BigDecimal expectedFee = baseFee.add(percentageFee);
            
            assertThat(fee).isEqualByComparingTo(expectedFee);
        }

        @Test
        @DisplayName("Debe rechazar estimación con monto nulo")
        void shouldRejectEstimationWithNullAmount() {
            assertThatThrownBy(() -> transferOrchestrator.estimateFee(null, TransferType.SAME_BANK))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }

    // ==================== MÉTODOS AUXILIARES ====================

    private void setupSuccessfulTransferMocks() {
        when(accountRepository.findByAccountNumber("1111111111"))
            .thenReturn(Optional.of(sourceAccount));
        when(accountRepository.findByAccountNumber("2222222222"))
            .thenReturn(Optional.of(targetAccount));
        when(accountValidator.canPerformOperations(any())).thenReturn(true);
        when(fraudDetectionService.validateTransfer(any())).thenReturn(true);
        when(auditService.logOperationStart(anyString(), anyString(), anyMap()))
            .thenReturn("AUDIT-123");
        when(accountRepository.save(any())).thenReturn(sourceAccount, targetAccount);
        
        Transaction transaction = createTransaction();
        when(transactionRepository.save(any())).thenReturn(transaction);
    }

    private void setupMocksForRollback() {
        when(accountRepository.findByAccountNumber(anyString()))
            .thenReturn(Optional.of(sourceAccount), Optional.of(targetAccount));
        when(accountValidator.canPerformOperations(any())).thenReturn(true);
        when(fraudDetectionService.validateTransfer(any())).thenReturn(true);
        when(auditService.logOperationStart(eq("TRANSFER"), anyString(), anyMap()))
            .thenReturn("AUDIT-123");
        when(auditService.logOperationStart(eq("ROLLBACK"), anyString(), anyMap()))
            .thenReturn("ROLLBACK-123");
        
        // Débito exitoso, crédito falla
        when(accountRepository.save(any()))
            .thenReturn(sourceAccount)
            .thenThrow(new RuntimeException("Database error"))
            .thenReturn(sourceAccount); // Para el rollback
    }

    private Transaction createTransaction() {
        Transaction transaction = new Transaction();
        transaction.setTransactionId("TRX-123");
        transaction.setStatus(TransactionStatus.COMPLETED);
        transaction.setType(TransactionType.TRANSFER);
        transaction.setAmount(transferRequest.getAmount());
        transaction.setProcessedAt(LocalDateTime.now());
        return transaction;
    }

    private List<TransferRequest> createMultipleTransferRequests(int count) {
        List<TransferRequest> requests = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            TransferRequest req = new TransferRequest();
            req.setSourceAccountNumber("1111111111");
            req.setTargetAccountNumber("2222222222");
            req.setAmount(BigDecimal.valueOf(10000 * (i + 1)));
            req.setTransferType(TransferType.SAME_BANK);
            req.setDescription("Batch transfer " + i);
            requests.add(req);
        }
        return requests;
    }
}
