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
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@DisplayName("PaymentProcessor - Tests Avanzados")
class PaymentProcessorTest {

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

    @InjectMocks
    private PaymentProcessor paymentProcessor;

    private Account testAccount;
    private PaymentRequest testRequest;
    private AutoCloseable mocks;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);

        testAccount = new Account();
        testAccount.setAccountNumber("1234567890");
        testAccount.setBalance(BigDecimal.valueOf(1000000));
        testAccount.setStatus(AccountStatus.ACTIVE);
        testAccount.setType(AccountType.SAVINGS);

        testRequest = new PaymentRequest();
        testRequest.setSourceAccountNumber("1234567890");
        testRequest.setMerchantId("MERCHANT123");
        testRequest.setAmount(BigDecimal.valueOf(50000));
        testRequest.setPaymentMethod(PaymentMethod.DEBIT_CARD);
        testRequest.setDescription("Test payment");
    }

    @AfterEach
    void tearDown() throws Exception {
        if (mocks != null) {
            mocks.close();
        }
    }

    @Nested
    @DisplayName("Proceso de Pago - Happy Path")
    class ProcessPaymentHappyPath {

        @Test
        @DisplayName("Debe procesar pago exitosamente con todos los datos válidos")
        void shouldProcessPaymentSuccessfully() {
            // Arrange
            when(accountRepository.findByAccountNumber(testRequest.getSourceAccountNumber()))
                .thenReturn(Optional.of(testAccount));
            when(fraudDetectionService.isBlacklisted(anyString())).thenReturn(false);
            when(fraudDetectionService.evaluateTransactionRisk(anyString(), any(BigDecimal.class)))
                .thenReturn(20);
            when(fraudDetectionService.validatePayment(any(PaymentRequest.class))).thenReturn(true);
            when(auditService.logOperationStart(anyString(), anyString(), anyMap()))
                .thenReturn("AUDIT-123");
            when(accountRepository.save(any(Account.class))).thenReturn(testAccount);
            
            Transaction transaction = new Transaction();
            transaction.setTransactionId("TRX-123");
            when(transactionRepository.save(any(Transaction.class))).thenReturn(transaction);

            // Act
            PaymentResult result = paymentProcessor.processPayment(testRequest);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.isSuccessful()).isTrue();
            assertThat(result.getPaymentId()).isEqualTo("TRX-123");
            assertThat(result.getAuthorizationCode()).startsWith("AUTH-");
            
            verify(accountRepository).findByAccountNumber(testRequest.getSourceAccountNumber());
            verify(accountRepository).save(testAccount);
            verify(fraudDetectionService).isBlacklisted(testRequest.getSourceAccountNumber());
            verify(fraudDetectionService).evaluateTransactionRisk(testRequest.getSourceAccountNumber(), 
                testRequest.getAmount());
            verify(transactionRepository).save(any(Transaction.class));
            verify(notificationService).sendPushNotification(anyString(), anyString(), anyString());
        }

        @Test
        @DisplayName("Debe verificar el orden correcto de operaciones")
        void shouldFollowCorrectOperationOrder() {
            // Arrange
            when(accountRepository.findByAccountNumber(anyString())).thenReturn(Optional.of(testAccount));
            when(fraudDetectionService.isBlacklisted(anyString())).thenReturn(false);
            when(fraudDetectionService.evaluateTransactionRisk(anyString(), any())).thenReturn(15);
            when(fraudDetectionService.validatePayment(any())).thenReturn(true);
            when(auditService.logOperationStart(anyString(), anyString(), anyMap())).thenReturn("AUDIT-123");
            when(accountRepository.save(any())).thenReturn(testAccount);
            when(transactionRepository.save(any())).thenReturn(createTransaction());
            
            // Act
            paymentProcessor.processPayment(testRequest);

            // Assert - Verificar orden con InOrder
            InOrder inOrder = inOrder(accountRepository, fraudDetectionService, 
                auditService, transactionRepository, notificationService);
            
            inOrder.verify(accountRepository).findByAccountNumber(anyString());
            inOrder.verify(fraudDetectionService).isBlacklisted(anyString());
            inOrder.verify(fraudDetectionService).evaluateTransactionRisk(anyString(), any());
            inOrder.verify(fraudDetectionService).validatePayment(any());
            inOrder.verify(auditService).logOperationStart(anyString(), anyString(), anyMap());
            inOrder.verify(accountRepository).save(any());
            inOrder.verify(transactionRepository).save(any());
            inOrder.verify(auditService).logOperationSuccess(anyString(), anyString());
            inOrder.verify(notificationService).sendPushNotification(anyString(), anyString(), anyString());
        }

        @Test
        @DisplayName("Debe capturar y validar metadata de auditoría")
        void shouldCaptureAuditMetadata() {
            // Arrange
            setupHappyPathMocks();
            ArgumentCaptor<Map<String, Object>> metadataCaptor = ArgumentCaptor.forClass(Map.class);

            // Act
            paymentProcessor.processPayment(testRequest);

            // Assert
            verify(auditService).logOperationStart(eq("PAYMENT"), 
                eq(testRequest.getSourceAccountNumber()), metadataCaptor.capture());
            
            Map<String, Object> metadata = metadataCaptor.getValue();
            assertThat(metadata).containsKey("amount");
            assertThat(metadata).containsKey("merchantId");
            assertThat(metadata).containsKey("paymentMethod");
            assertThat(metadata).containsKey("riskScore");
            assertThat(metadata.get("merchantId")).isEqualTo("MERCHANT123");
        }

        @Test
        @DisplayName("Debe calcular correctamente la comisión")
        void shouldCalculateCommissionCorrectly() {
            // Arrange
            testRequest.setPaymentMethod(PaymentMethod.CREDIT_CARD);
            setupHappyPathMocks();

            // Act
            PaymentResult result = paymentProcessor.processPayment(testRequest);

            // Assert
            BigDecimal expectedCommission = testRequest.getAmount()
                .multiply(BigDecimal.valueOf(0.015))
                .setScale(2, java.math.RoundingMode.HALF_UP);
            
            assertThat(result.getCommission()).isEqualByComparingTo(expectedCommission);
        }
    }

    @Nested
    @DisplayName("Detección de Fraude")
    class FraudDetectionTests {

        @Test
        @DisplayName("Debe rechazar pago de cuenta en lista negra")
        void shouldRejectBlacklistedAccount() {
            // Arrange
            when(accountRepository.findByAccountNumber(anyString())).thenReturn(Optional.of(testAccount));
            when(fraudDetectionService.isBlacklisted(testRequest.getSourceAccountNumber()))
                .thenReturn(true);

            // Act
            PaymentResult result = paymentProcessor.processPayment(testRequest);

            // Assert
            assertThat(result.isSuccessful()).isFalse();
            assertThat(result.getErrorCode()).isEqualTo("BLACKLISTED");
            assertThat(result.getMessage()).contains("bloqueada por seguridad");
            
            verify(fraudDetectionService).isBlacklisted(testRequest.getSourceAccountNumber());
            verify(transactionRepository, never()).save(any());
        }

        @Test
        @DisplayName("Debe rechazar pago con alto riesgo de fraude")
        void shouldRejectHighRiskPayment() {
            // Arrange
            when(accountRepository.findByAccountNumber(anyString())).thenReturn(Optional.of(testAccount));
            when(fraudDetectionService.isBlacklisted(anyString())).thenReturn(false);
            when(fraudDetectionService.evaluateTransactionRisk(anyString(), any()))
                .thenReturn(85); // Alto riesgo
            doNothing().when(fraudDetectionService).reportSuspiciousActivity(anyString(), anyString());

            // Act
            PaymentResult result = paymentProcessor.processPayment(testRequest);

            // Assert
            assertThat(result.isSuccessful()).isFalse();
            assertThat(result.getErrorCode()).isEqualTo("HIGH_RISK");
            assertThat(result.getMessage()).contains("políticas de seguridad");
            
            verify(fraudDetectionService).reportSuspiciousActivity(anyString(), contains("score 85"));
            verify(transactionRepository, never()).save(any());
        }



        @Test
        @DisplayName("Debe rechazar cuando la validación de fraude falla")
        void shouldRejectWhenFraudValidationFails() {
            // Arrange
            when(accountRepository.findByAccountNumber(anyString())).thenReturn(Optional.of(testAccount));
            when(fraudDetectionService.isBlacklisted(anyString())).thenReturn(false);
            when(fraudDetectionService.evaluateTransactionRisk(anyString(), any())).thenReturn(30);
            when(fraudDetectionService.validatePayment(testRequest)).thenReturn(false);

            // Act
            PaymentResult result = paymentProcessor.processPayment(testRequest);

            // Assert
            assertThat(result.isSuccessful()).isFalse();
            assertThat(result.getErrorCode()).isEqualTo("FRAUD_VALIDATION_FAILED");
            verify(transactionRepository, never()).save(any());
        }

        @Test
        @DisplayName("Debe enviar email adicional para riesgo medio")
        void shouldSendAdditionalEmailForMediumRisk() {
            // Arrange
            setupHappyPathMocks();
            when(fraudDetectionService.evaluateTransactionRisk(anyString(), any()))
                .thenReturn(50); // Riesgo medio

            // Act
            paymentProcessor.processPayment(testRequest);

            // Assert
            verify(notificationService).sendPushNotification(anyString(), anyString(), anyString());
            verify(notificationService).sendEmail(contains("@notification.com"), 
                eq("Alerta de seguridad"), anyString());
        }
    }

    @Nested
    @DisplayName("Validación de Horarios de Negocio")
    class BusinessHoursValidationTests {

        @Test
        @DisplayName("Debe rechazar pagos grandes los fines de semana")
        void shouldRejectLargePaymentsOnWeekends() {
            // Arrange
            testRequest.setAmount(BigDecimal.valueOf(15000000)); // Mayor al umbral
            when(accountRepository.findByAccountNumber(anyString())).thenReturn(Optional.of(testAccount));
            
            // Act & Assert
            assertThatThrownBy(() -> paymentProcessor.processPayment(testRequest))
                .isInstanceOf(TransactionNotAllowedException.class)
                .hasMessageContaining("fines de semana");
        }

        @Test
        @DisplayName("Debe rechazar pagos grandes fuera de horario")
        void shouldRejectLargePaymentsOutsideBusinessHours() {
            // Arrange
            testRequest.setAmount(BigDecimal.valueOf(15000000));
            when(accountRepository.findByAccountNumber(anyString())).thenReturn(Optional.of(testAccount));
            
            // Act & Assert - Este test depende de la hora actual
            // En producción se usaría una clase Clock mockeada
            assertThatThrownBy(() -> paymentProcessor.processPayment(testRequest))
                .isInstanceOf(TransactionNotAllowedException.class);
        }


    }

    @Nested
    @DisplayName("Validación de Estado de Cuenta")
    class AccountStatusValidationTests {

        @ParameterizedTest
        @EnumSource(value = AccountStatus.class, names = {"BLOCKED", "CLOSED", "INACTIVE"})
        @DisplayName("Debe rechazar pagos de cuentas no activas")
        void shouldRejectPaymentsFromNonActiveAccounts(AccountStatus status) {
            // Arrange
            testAccount.setStatus(status);
            when(accountRepository.findByAccountNumber(anyString())).thenReturn(Optional.of(testAccount));

            // Act & Assert
            assertThatThrownBy(() -> paymentProcessor.processPayment(testRequest))
                .isInstanceOf(TransactionNotAllowedException.class);
        }
    }

    @Nested
    @DisplayName("Validación de Fondos")
    class InsufficientFundsTests {

        @Test
        @DisplayName("Debe rechazar pago con fondos insuficientes")
        void shouldRejectPaymentWithInsufficientFunds() {
            // Arrange
            testAccount.setBalance(BigDecimal.valueOf(1000)); // Menor al monto requerido
            when(accountRepository.findByAccountNumber(anyString())).thenReturn(Optional.of(testAccount));
            when(fraudDetectionService.isBlacklisted(anyString())).thenReturn(false);
            when(fraudDetectionService.evaluateTransactionRisk(anyString(), any())).thenReturn(20);
            when(fraudDetectionService.validatePayment(any())).thenReturn(true);

            // Act & Assert
            assertThatThrownBy(() -> paymentProcessor.processPayment(testRequest))
                .isInstanceOf(InsufficientFundsException.class);
            
            verify(transactionRepository, never()).save(any());
        }

        @Test
        @DisplayName("Debe considerar comisión al validar fondos")
        void shouldConsiderCommissionWhenValidatingFunds() {
            // Arrange
            testRequest.setPaymentMethod(PaymentMethod.CREDIT_CARD);
            BigDecimal exactAmount = testRequest.getAmount()
                .multiply(BigDecimal.valueOf(1.015)); // Monto + comisión
            testAccount.setBalance(exactAmount.subtract(BigDecimal.ONE)); // Justo insuficiente
            
            when(accountRepository.findByAccountNumber(anyString())).thenReturn(Optional.of(testAccount));
            when(fraudDetectionService.isBlacklisted(anyString())).thenReturn(false);
            when(fraudDetectionService.evaluateTransactionRisk(anyString(), any())).thenReturn(15);
            when(fraudDetectionService.validatePayment(any())).thenReturn(true);
            when(auditService.logOperationStart(anyString(), anyString(), anyMap())).thenReturn("AUDIT-123");
            when(transactionRepository.save(any())).thenReturn(createTransaction());

            // Act & Assert
            assertThatThrownBy(() -> paymentProcessor.processPayment(testRequest))
                .isInstanceOf(InsufficientFundsException.class);
        }
    }

    @Nested
    @DisplayName("Validación de Límites de Método de Pago")
    class PaymentMethodLimitsTests {

        @ParameterizedTest
        @CsvSource({
            "DEBIT_CARD, 6000000",
            "QR_CODE, 3000000"
        })
        @DisplayName("Debe rechazar pagos que exceden límite del método")
        void shouldRejectPaymentsExceedingMethodLimit(PaymentMethod method, long requestAmount) {
            // Arrange
            testRequest.setPaymentMethod(method);
            testRequest.setAmount(BigDecimal.valueOf(requestAmount));
            testAccount.setBalance(BigDecimal.valueOf(20000000)); // Balance alto
            
            when(accountRepository.findByAccountNumber(anyString())).thenReturn(Optional.of(testAccount));
            when(fraudDetectionService.isBlacklisted(anyString())).thenReturn(false);
            when(fraudDetectionService.evaluateTransactionRisk(anyString(), any())).thenReturn(10);
            when(auditService.logOperationStart(anyString(), anyString(), anyMap())).thenReturn("AUDIT-123");
            when(fraudDetectionService.validatePayment(any())).thenReturn(true);

            // Act & Assert
            assertThatThrownBy(() -> paymentProcessor.processPayment(testRequest))
                .isInstanceOf(LimitExceededException.class);
        }
    }

    @Nested
    @DisplayName("Validación de Request")
    class PaymentRequestValidationTests {

        @Test
        @DisplayName("Debe rechazar request nulo")
        void shouldRejectNullRequest() {
            assertThatThrownBy(() -> paymentProcessor.processPayment(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no puede ser nula");
        }

        @Test
        @DisplayName("Debe rechazar cuenta origen vacía")
        void shouldRejectEmptySourceAccount() {
            testRequest.setSourceAccountNumber("");
            
            assertThatThrownBy(() -> paymentProcessor.processPayment(testRequest))
                .isInstanceOf(AccountValidationException.class);
        }

        @Test
        @DisplayName("Debe rechazar merchantId nulo")
        void shouldRejectNullMerchantId() {
            testRequest.setMerchantId(null);
            
            assertThatThrownBy(() -> paymentProcessor.processPayment(testRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("comercio es requerido");
        }

        @ParameterizedTest
        @ValueSource(doubles = {0, -1, -100})
        @DisplayName("Debe rechazar montos inválidos")
        void shouldRejectInvalidAmounts(double amount) {
            testRequest.setAmount(BigDecimal.valueOf(amount));
            
            assertThatThrownBy(() -> paymentProcessor.processPayment(testRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("mayor a cero");
        }

        @Test
        @DisplayName("Debe rechazar método de pago nulo")
        void shouldRejectNullPaymentMethod() {
            testRequest.setPaymentMethod(null);
            
            assertThatThrownBy(() -> paymentProcessor.processPayment(testRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("método de pago es requerido");
        }
    }

    @Nested
    @DisplayName("Proceso de Reembolso")
    class RefundProcessTests {

        private Transaction originalTransaction;

        @BeforeEach
        void setupRefund() {
            originalTransaction = new Transaction();
            originalTransaction.setTransactionId("TRX-ORIGINAL");
            originalTransaction.setSourceAccountNumber("1234567890");
            originalTransaction.setAmount(BigDecimal.valueOf(50000));
            originalTransaction.setType(TransactionType.PAYMENT);
            originalTransaction.setStatus(TransactionStatus.COMPLETED);
        }

        @Test
        @DisplayName("Debe procesar reembolso completo exitosamente")
        void shouldProcessFullRefundSuccessfully() {
            // Arrange
            when(transactionRepository.findById("TRX-ORIGINAL"))
                .thenReturn(Optional.of(originalTransaction));
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(testAccount));
            when(accountRepository.save(any())).thenReturn(testAccount);
            when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            doNothing().when(auditService).logBalanceChange(anyString(), any(), any(), anyString());
            doNothing().when(notificationService).notifyTransactionCompleted(any());

            // Act
            PaymentResult result = paymentProcessor.processRefund("TRX-ORIGINAL", 
                BigDecimal.valueOf(50000));

            // Assert
            assertThat(result.isSuccessful()).isTrue();
            assertThat(result.getAuthorizationCode()).startsWith("REF-");
            assertThat(result.getCommission()).isEqualByComparingTo(BigDecimal.ZERO);
            
            verify(transactionRepository, times(2)).save(any(Transaction.class));
            verify(notificationService).notifyTransactionCompleted(any());
        }

        @Test
        @DisplayName("Debe procesar reembolso parcial exitosamente")
        void shouldProcessPartialRefundSuccessfully() {
            // Arrange
            when(transactionRepository.findById(anyString()))
                .thenReturn(Optional.of(originalTransaction));
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(testAccount));
            when(accountRepository.save(any())).thenReturn(testAccount);
            when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            // Act
            BigDecimal partialAmount = BigDecimal.valueOf(25000);
            PaymentResult result = paymentProcessor.processRefund("TRX-ORIGINAL", partialAmount);

            // Assert
            assertThat(result.isSuccessful()).isTrue();
            assertThat(result.getTotalAmount()).isEqualByComparingTo(partialAmount);
        }

        @Test
        @DisplayName("Debe rechazar reembolso de transacción no encontrada")
        void shouldRejectRefundForNotFoundTransaction() {
            // Arrange
            when(transactionRepository.findById(anyString())).thenReturn(Optional.empty());

            // Act & Assert
            assertThatThrownBy(() -> paymentProcessor.processRefund("TRX-NOTFOUND", 
                BigDecimal.valueOf(1000)))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("no encontrada");
        }

        @Test
        @DisplayName("Debe rechazar reembolso de transacción no completada")
        void shouldRejectRefundForNonCompletedTransaction() {
            // Arrange
            originalTransaction.setStatus(TransactionStatus.PENDING);
            when(transactionRepository.findById(anyString()))
                .thenReturn(Optional.of(originalTransaction));

            // Act & Assert
            assertThatThrownBy(() -> paymentProcessor.processRefund("TRX-ORIGINAL", 
                BigDecimal.valueOf(1000)))
                .isInstanceOf(TransactionNotAllowedException.class)
                .hasMessageContaining("completadas");
        }

        @Test
        @DisplayName("Debe rechazar reembolso de transacciones que no son pagos")
        void shouldRejectRefundForNonPaymentTransactions() {
            // Arrange
            originalTransaction.setType(TransactionType.DEPOSIT);
            when(transactionRepository.findById(anyString()))
                .thenReturn(Optional.of(originalTransaction));

            // Act & Assert
            assertThatThrownBy(() -> paymentProcessor.processRefund("TRX-ORIGINAL", 
                BigDecimal.valueOf(1000)))
                .isInstanceOf(TransactionNotAllowedException.class)
                .hasMessageContaining("pagos");
        }

        @Test
        @DisplayName("Debe rechazar reembolso mayor al monto original")
        void shouldRejectRefundExceedingOriginalAmount() {
            // Arrange
            when(transactionRepository.findById(anyString()))
                .thenReturn(Optional.of(originalTransaction));

            // Act & Assert
            assertThatThrownBy(() -> paymentProcessor.processRefund("TRX-ORIGINAL", 
                BigDecimal.valueOf(100000)))
                .isInstanceOf(LimitExceededException.class);
        }
    }

    @Nested
    @DisplayName("Validación Previa de Pago")
    class CanProcessPaymentTests {

        @Test
        @DisplayName("Debe retornar true cuando el pago puede procesarse")
        void shouldReturnTrueWhenPaymentCanBeProcessed() {
            // Arrange
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(testAccount));
            when(fraudDetectionService.isBlacklisted(anyString())).thenReturn(false);

            // Act
            boolean canProcess = paymentProcessor.canProcessPayment(testRequest);

            // Assert
            assertThat(canProcess).isTrue();
        }

        @Test
        @DisplayName("Debe retornar false cuando la cuenta no existe")
        void shouldReturnFalseWhenAccountNotFound() {
            // Arrange
            when(accountRepository.findByAccountNumber(anyString())).thenReturn(Optional.empty());

            // Act
            boolean canProcess = paymentProcessor.canProcessPayment(testRequest);

            // Assert
            assertThat(canProcess).isFalse();
        }

        @Test
        @DisplayName("Debe retornar false cuando la cuenta está en lista negra")
        void shouldReturnFalseWhenBlacklisted() {
            // Arrange
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(testAccount));
            when(fraudDetectionService.isBlacklisted(anyString())).thenReturn(true);

            // Act
            boolean canProcess = paymentProcessor.canProcessPayment(testRequest);

            // Assert
            assertThat(canProcess).isFalse();
        }

        @Test
        @DisplayName("Debe retornar false cuando no hay fondos suficientes")
        void shouldReturnFalseWhenInsufficientFunds() {
            // Arrange
            testAccount.setBalance(BigDecimal.valueOf(1000));
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(testAccount));
            when(fraudDetectionService.isBlacklisted(anyString())).thenReturn(false);

            // Act
            boolean canProcess = paymentProcessor.canProcessPayment(testRequest);

            // Assert
            assertThat(canProcess).isFalse();
        }

        @Test
        @DisplayName("Debe manejar excepciones y retornar false")
        void shouldReturnFalseOnException() {
            // Arrange
            testRequest.setSourceAccountNumber(null);

            // Act
            boolean canProcess = paymentProcessor.canProcessPayment(testRequest);

            // Assert
            assertThat(canProcess).isFalse();
        }
    }

    @Nested
    @DisplayName("Manejo de Errores y Auditoría")
    class ErrorHandlingAndAuditTests {

        @Test
        @DisplayName("Debe registrar fallo en auditoría cuando ocurre error")
        void shouldLogAuditFailureOnError() {
            // Arrange
            when(accountRepository.findByAccountNumber(anyString()))
                .thenReturn(Optional.of(testAccount));
            when(fraudDetectionService.isBlacklisted(anyString())).thenReturn(false);
            when(fraudDetectionService.evaluateTransactionRisk(anyString(), any())).thenReturn(10);
            when(fraudDetectionService.validatePayment(any())).thenReturn(true);
            when(auditService.logOperationStart(anyString(), anyString(), anyMap()))
                .thenReturn("AUDIT-123");
            when(accountRepository.save(any()))
                .thenThrow(new RuntimeException("Database error"));
            doNothing().when(auditService).logOperationFailure(anyString(), anyString(), anyString());

            // Act & Assert
            assertThatThrownBy(() -> paymentProcessor.processPayment(testRequest))
                .isInstanceOf(RuntimeException.class);
            
            verify(auditService).logOperationFailure(eq("AUDIT-123"), 
                eq("PROCESSING_ERROR"), anyString());
        }

        @Test
        @DisplayName("Debe lanzar AccountNotFoundException cuando la cuenta no existe")
        void shouldThrowAccountNotFoundExceptionWhenAccountDoesNotExist() {
            // Arrange
            when(accountRepository.findByAccountNumber(anyString())).thenReturn(Optional.empty());

            // Act & Assert
            assertThatThrownBy(() -> paymentProcessor.processPayment(testRequest))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessageContaining(testRequest.getSourceAccountNumber());
        }
    }

    // Métodos de utilidad privados
    private void setupHappyPathMocks() {
        when(accountRepository.findByAccountNumber(anyString())).thenReturn(Optional.of(testAccount));
        when(fraudDetectionService.isBlacklisted(anyString())).thenReturn(false);
        when(fraudDetectionService.evaluateTransactionRisk(anyString(), any())).thenReturn(20);
        when(fraudDetectionService.validatePayment(any())).thenReturn(true);
        when(auditService.logOperationStart(anyString(), anyString(), anyMap())).thenReturn("AUDIT-123");
        when(accountRepository.save(any())).thenReturn(testAccount);
        when(transactionRepository.save(any())).thenReturn(createTransaction());
    }

    private Transaction createTransaction() {
        Transaction transaction = new Transaction();
        transaction.setTransactionId("TRX-" + System.currentTimeMillis());
        transaction.setStatus(TransactionStatus.COMPLETED);
        transaction.setType(TransactionType.PAYMENT);
        transaction.setAmount(testRequest.getAmount());
        return transaction;
    }
}
