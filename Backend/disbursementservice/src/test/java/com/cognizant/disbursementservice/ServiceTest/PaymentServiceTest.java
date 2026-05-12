package com.cognizant.disbursementservice.ServiceTest;

import com.cognizant.disbursementservice.dao.DisbursementRepository;
import com.cognizant.disbursementservice.dao.PaymentRepository;
import com.cognizant.disbursementservice.dto.PaymentRequestDto;
import com.cognizant.disbursementservice.dto.PaymentResponseDto;
import com.cognizant.disbursementservice.entity.Disbursement;
import com.cognizant.disbursementservice.entity.Payment;
import com.cognizant.disbursementservice.exception.ResourceNotFoundException;
import com.cognizant.disbursementservice.externalservice.NotificationServiceClient;
import com.cognizant.disbursementservice.service.PaymentServiceImpl;
import com.cognizant.notificationservice.dto.NotificationRequestDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private DisbursementRepository disbursementRepository;

    @Mock
    private NotificationServiceClient notificationServiceClient;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    private Payment payment;
    private Disbursement disbursement;
    private PaymentRequestDto requestDto;
    private PaymentResponseDto responseDto;

    @BeforeEach
    void setUp() {
        disbursement = Disbursement.builder()
                .disbursementId(1L)
                .applicationId(100L)
                .citizenId(200L)
                .amount(BigDecimal.valueOf(5000.00))
                .date(LocalDate.now())
                .status(Disbursement.DisbursementStatus.PENDING)
                .createdAt(null)
                .build();

        payment = Payment.builder()
                .paymentId(1L)
                .disbursementId(1L)
                .method(Payment.PaymentMethod.BANK)
                .date(LocalDate.now())
                .status(Payment.PaymentStatus.PENDING)
                .createdAt(null)
                .build();

        requestDto = PaymentRequestDto.builder()
                .disbursementId(1L)
                .method(Payment.PaymentMethod.BANK)
                .build();

        responseDto = PaymentResponseDto.builder()
                .paymentId(1L)
                .disbursementId(1L)
                .method(Payment.PaymentMethod.BANK)
                .date(LocalDate.now())
                .status(Payment.PaymentStatus.PENDING)
                .build();
    }

    @Test
    void createPayment_ShouldCreateAndReturnDto_WhenValidRequest() {
        // Arrange
        when(disbursementRepository.findById(1L)).thenReturn(Optional.of(disbursement));
        when(paymentRepository.save(any(Payment.class))).thenReturn(payment);
        when(notificationServiceClient.createNotification(any(NotificationRequestDto.class))).thenReturn(null);

        // Act
        PaymentResponseDto result = paymentService.createPayment(requestDto);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getPaymentId()).isEqualTo(1L);
        assertThat(result.getDisbursementId()).isEqualTo(1L);
        assertThat(result.getMethod()).isEqualTo(Payment.PaymentMethod.BANK);
        verify(disbursementRepository).findById(1L);
        verify(paymentRepository).save(any(Payment.class));
        verify(notificationServiceClient).createNotification(any(NotificationRequestDto.class));
    }

    @Test
    void createPayment_ShouldThrowException_WhenDisbursementNotFound() {
        // Arrange
        when(disbursementRepository.findById(1L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> paymentService.createPayment(requestDto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Disbursement not found: 1");
        verify(disbursementRepository).findById(1L);
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void createPayment_ShouldHandleNotificationFailureGracefully() {
        // Arrange
        when(disbursementRepository.findById(1L)).thenReturn(Optional.of(disbursement));
        when(paymentRepository.save(any(Payment.class))).thenReturn(payment);
        when(notificationServiceClient.createNotification(any(NotificationRequestDto.class)))
                .thenThrow(new RuntimeException("Notification service unavailable"));

        // Act
        PaymentResponseDto result = paymentService.createPayment(requestDto);

        // Assert
        assertThat(result).isNotNull();
        verify(notificationServiceClient).createNotification(any(NotificationRequestDto.class));
    }

    @Test
    void getPaymentById_ShouldReturnDto_WhenPaymentExists() {
        // Arrange
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));

        // Act
        PaymentResponseDto result = paymentService.getPaymentById(1L);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getPaymentId()).isEqualTo(1L);
        verify(paymentRepository).findById(1L);
    }

    @Test
    void getPaymentById_ShouldThrowException_WhenPaymentNotFound() {
        // Arrange
        when(paymentRepository.findById(1L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> paymentService.getPaymentById(1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Payment not found: 1");
        verify(paymentRepository).findById(1L);
    }

    @Test
    void getPaymentsByDisbursement_ShouldReturnListOfDtos() {
        // Arrange
        List<Payment> payments = Arrays.asList(payment);
        when(paymentRepository.findByDisbursementId(1L)).thenReturn(payments);

        // Act
        List<PaymentResponseDto> result = paymentService.getPaymentsByDisbursement(1L);

        // Assert
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getDisbursementId()).isEqualTo(1L);
        verify(paymentRepository).findByDisbursementId(1L);
    }
}
