package com.cognizant.disbursementservice.ServiceTest;

import com.cognizant.disbursementservice.dao.DisbursementRepository;
import com.cognizant.disbursementservice.dto.DisbursementRequestDto;
import com.cognizant.disbursementservice.dto.DisbursementResponseDto;
import com.cognizant.disbursementservice.entity.Disbursement;
import com.cognizant.disbursementservice.exception.ResourceNotFoundException;
import com.cognizant.disbursementservice.externalservice.NotificationServiceClient;
import com.cognizant.disbursementservice.service.DisbursementServiceImpl;
import com.cognizant.notificationservice.dto.NotificationRequestDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DisbursementServiceTest {

        @Mock
        private DisbursementRepository disbursementRepository;

        @Mock
        private NotificationServiceClient notificationServiceClient;

        @InjectMocks
        private DisbursementServiceImpl disbursementService;

        private Disbursement disbursement;
        private DisbursementRequestDto requestDto;
        private DisbursementResponseDto responseDto;

        @BeforeEach
        void setUp() {
            disbursement = Disbursement.builder()
                    .disbursementId(1L)
                    .applicationId(100L)
                    .citizenId(200L)
                    .amount(BigDecimal.valueOf(5000.00))
                    .date(LocalDate.now())
                    .status(Disbursement.DisbursementStatus.PENDING)
                    .createdAt(LocalDateTime.now())
                    .build();

            requestDto = DisbursementRequestDto.builder()
                    .applicationId(100L)
                    .citizenId(200L)
                    .amount(BigDecimal.valueOf(5000.00))
                    .build();

            responseDto = DisbursementResponseDto.builder()
                    .disbursementId(1L)
                    .applicationId(100L)
                    .amount(BigDecimal.valueOf(5000.00))
                    .date(LocalDate.now())
                    .status(Disbursement.DisbursementStatus.PENDING)
                    .createdAt(LocalDateTime.now())
                    .build();
        }

        @Test
        void createDisbursement_ShouldCreateAndReturnDto_WhenValidRequest() {
            // Arrange
            when(disbursementRepository.save(any(Disbursement.class))).thenReturn(disbursement);
            when(notificationServiceClient.createNotification(any(NotificationRequestDto.class))).thenReturn(null);

            // Act
            DisbursementResponseDto result = disbursementService.createDisbursement(requestDto);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getDisbursementId()).isEqualTo(1L);
            assertThat(result.getApplicationId()).isEqualTo(100L);
            assertThat(result.getAmount()).isEqualByComparingTo(BigDecimal.valueOf(5000.00));
            verify(disbursementRepository).save(any(Disbursement.class));
            verify(notificationServiceClient).createNotification(any(NotificationRequestDto.class));
        }

        @Test
        void createDisbursement_ShouldHandleNotificationFailureGracefully() {
            // Arrange
            when(disbursementRepository.save(any(Disbursement.class))).thenReturn(disbursement);
            when(notificationServiceClient.createNotification(any(NotificationRequestDto.class)))
                    .thenThrow(new RuntimeException("Notification service unavailable"));

            // Act
            DisbursementResponseDto result = disbursementService.createDisbursement(requestDto);

            // Assert
            assertThat(result).isNotNull();
            verify(disbursementRepository).save(any(Disbursement.class));
            verify(notificationServiceClient).createNotification(any(NotificationRequestDto.class));
        }

        @Test
        void getDisbursementById_ShouldReturnDto_WhenDisbursementExists() {
            // Arrange
            when(disbursementRepository.findById(1L)).thenReturn(Optional.of(disbursement));

            // Act
            DisbursementResponseDto result = disbursementService.getDisbursementById(1L);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getDisbursementId()).isEqualTo(1L);
            verify(disbursementRepository).findById(1L);
        }

        @Test
        void getDisbursementById_ShouldThrowException_WhenDisbursementNotFound() {
            // Arrange
            when(disbursementRepository.findById(1L)).thenReturn(Optional.empty());

            // Act & Assert
            assertThatThrownBy(() -> disbursementService.getDisbursementById(1L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Disbursement not found: 1");
            verify(disbursementRepository).findById(1L);
        }

        @Test
        void getDisbursementsByApplication_ShouldReturnListOfDtos() {
            // Arrange
            List<Disbursement> disbursements = Arrays.asList(disbursement);
            when(disbursementRepository.findByApplicationId(100L)).thenReturn(disbursements);

            // Act
            List<DisbursementResponseDto> result = disbursementService.getDisbursementsByApplication(100L);

            // Assert
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getApplicationId()).isEqualTo(100L);
            verify(disbursementRepository).findByApplicationId(100L);
        }

        @Test
        void getAllDisbursements_ShouldReturnListOfAllDtos() {
            // Arrange
            List<Disbursement> disbursements = Arrays.asList(disbursement);
            when(disbursementRepository.findAll()).thenReturn(disbursements);

            // Act
            List<DisbursementResponseDto> result = disbursementService.getAllDisbursements();

            // Assert
            assertThat(result).hasSize(1);
            verify(disbursementRepository).findAll();
        }

        @Test
        void updateStatus_ShouldUpdateAndReturnDto_WhenDisbursementExists() {
            // Arrange
            Disbursement updatedDisbursement = Disbursement.builder()
                    .disbursementId(1L)
                    .applicationId(100L)
                    .citizenId(200L)
                    .amount(BigDecimal.valueOf(5000.00))
                    .date(LocalDate.now())
                    .status(Disbursement.DisbursementStatus.PROCESSED)
                    .createdAt(LocalDateTime.now())
                    .build();
            when(disbursementRepository.findById(1L)).thenReturn(Optional.of(disbursement));
            when(disbursementRepository.save(any(Disbursement.class))).thenReturn(updatedDisbursement);
            when(notificationServiceClient.createNotification(any(NotificationRequestDto.class))).thenReturn(null);

            // Act
            DisbursementResponseDto result = disbursementService.updateStatus(1L, "processed");

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getStatus()).isEqualTo(Disbursement.DisbursementStatus.PROCESSED);
            verify(disbursementRepository).findById(1L);
            verify(disbursementRepository).save(any(Disbursement.class));
            verify(notificationServiceClient).createNotification(any(NotificationRequestDto.class));
        }

        @Test
        void updateStatus_ShouldThrowException_WhenDisbursementNotFound() {
            // Arrange
            when(disbursementRepository.findById(1L)).thenReturn(Optional.empty());

            // Act & Assert
            assertThatThrownBy(() -> disbursementService.updateStatus(1L, "processed"))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Disbursement not found: 1");
            verify(disbursementRepository).findById(1L);
            verify(disbursementRepository, never()).save(any(Disbursement.class));
        }

        @Test
        void updateStatus_ShouldHandleNotificationFailureGracefully() {
            // Arrange
            Disbursement updatedDisbursement = Disbursement.builder()
                    .disbursementId(1L)
                    .applicationId(100L)
                    .citizenId(200L)
                    .amount(BigDecimal.valueOf(5000.00))
                    .date(LocalDate.now())
                    .status(Disbursement.DisbursementStatus.PROCESSED)
                    .createdAt(LocalDateTime.now())
                    .build();
            when(disbursementRepository.findById(1L)).thenReturn(Optional.of(disbursement));
            when(disbursementRepository.save(any(Disbursement.class))).thenReturn(updatedDisbursement);
            when(notificationServiceClient.createNotification(any(NotificationRequestDto.class)))
                    .thenThrow(new RuntimeException("Notification service unavailable"));

            // Act
            DisbursementResponseDto result = disbursementService.updateStatus(1L, "processed");

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getStatus()).isEqualTo(Disbursement.DisbursementStatus.PROCESSED);
            verify(notificationServiceClient).createNotification(any(NotificationRequestDto.class));
        }
    }

