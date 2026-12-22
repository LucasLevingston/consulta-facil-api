package com.consultafacil.application.service.notification;

import com.consultafacil.api.dto.notification.NotificationResponseDTO;
import com.consultafacil.domain.entity.Notification;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.NotificationStatus;
import com.consultafacil.domain.enums.NotificationType;
import com.consultafacil.domain.port.out.notification.NotificationRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetMyNotificationsServiceTest {

    @Mock
    NotificationRepositoryPort notificationRepository;

    @Mock
    NotificationMapper notificationMapper;

    GetMyNotificationsService service;

    User targetUser;

    @BeforeEach
    void setUp() {
        service = new GetMyNotificationsService(notificationRepository, notificationMapper);
        targetUser = User.builder()
                .id("user-1")
                .name("João Silva")
                .email("joao@example.com")
                .build();
    }

    @Test
    void execute_returnsNotificationsOrderedByCreatedAtDesc() {
        LocalDateTime now = LocalDateTime.now();

        Notification notif1 = Notification.builder()
                .id("notif-1")
                .type(NotificationType.APPOINTMENT_CONFIRMED)
                .title("Consulta Confirmada")
                .message("Sua consulta foi confirmada")
                .targetUser(targetUser)
                .status(NotificationStatus.PENDING)
                .createdAt(now.minusHours(2))
                .build();

        Notification notif2 = Notification.builder()
                .id("notif-2")
                .type(NotificationType.APPOINTMENT_SCHEDULED)
                .title("Lembrete de Consulta")
                .message("Sua consulta é amanhã")
                .targetUser(targetUser)
                .status(NotificationStatus.READ)
                .createdAt(now)
                .build();

        when(notificationRepository.findByTargetUserIdOrderByCreatedAtDesc("user-1"))
                .thenReturn(List.of(notif2, notif1));

        NotificationResponseDTO dto1 = NotificationResponseDTO.builder()
                .id("notif-2")
                .type(NotificationType.APPOINTMENT_SCHEDULED)
                .title("Lembrete de Consulta")
                .status(NotificationStatus.READ)
                .createdAt(now)
                .build();

        NotificationResponseDTO dto2 = NotificationResponseDTO.builder()
                .id("notif-1")
                .type(NotificationType.APPOINTMENT_CONFIRMED)
                .title("Consulta Confirmada")
                .status(NotificationStatus.PENDING)
                .createdAt(now.minusHours(2))
                .build();

        when(notificationMapper.toResponseDTO(notif2)).thenReturn(dto1);
        when(notificationMapper.toResponseDTO(notif1)).thenReturn(dto2);

        List<NotificationResponseDTO> result = service.execute("user-1");

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo("notif-2");
        assertThat(result.get(1).getId()).isEqualTo("notif-1");

        verify(notificationRepository).findByTargetUserIdOrderByCreatedAtDesc("user-1");
    }

    @Test
    void execute_emptyList_whenNoNotifications() {
        when(notificationRepository.findByTargetUserIdOrderByCreatedAtDesc("user-1"))
                .thenReturn(Collections.emptyList());

        List<NotificationResponseDTO> result = service.execute("user-1");

        assertThat(result).isEmpty();
    }

    @Test
    void execute_mapsAllFieldsCorrectly() {
        LocalDateTime createdAt = LocalDateTime.now();

        Notification notification = Notification.builder()
                .id("notif-100")
                .type(NotificationType.APPOINTMENT_CONFIRMED)
                .title("Confirmação")
                .message("Consulta confirmada")
                .targetUser(targetUser)
                .status(NotificationStatus.READ)
                .createdAt(createdAt)
                .build();

        when(notificationRepository.findByTargetUserIdOrderByCreatedAtDesc("user-1"))
                .thenReturn(List.of(notification));

        NotificationResponseDTO mappedDto = NotificationResponseDTO.builder()
                .id("notif-100")
                .type(NotificationType.APPOINTMENT_CONFIRMED)
                .title("Confirmação")
                .message("Consulta confirmada")
                .status(NotificationStatus.READ)
                .createdAt(createdAt)
                .build();

        when(notificationMapper.toResponseDTO(notification)).thenReturn(mappedDto);

        List<NotificationResponseDTO> result = service.execute("user-1");

        assertThat(result).hasSize(1);
        NotificationResponseDTO dto = result.get(0);
        assertThat(dto.getId()).isEqualTo("notif-100");
        assertThat(dto.getType()).isEqualTo(NotificationType.APPOINTMENT_CONFIRMED);
        assertThat(dto.getTitle()).isEqualTo("Confirmação");
        assertThat(dto.getMessage()).isEqualTo("Consulta confirmada");
        assertThat(dto.getStatus()).isEqualTo(NotificationStatus.READ);
        assertThat(dto.getCreatedAt()).isEqualTo(createdAt);
    }

    @Test
    void execute_multipleNotifications_maintainsOrder() {
        LocalDateTime base = LocalDateTime.now();

        Notification notif1 = Notification.builder()
                .id("n1")
                .type(NotificationType.APPOINTMENT_CONFIRMED)
                .title("N1")
                .targetUser(targetUser)
                .status(NotificationStatus.PENDING)
                .createdAt(base.minusHours(3))
                .build();

        Notification notif2 = Notification.builder()
                .id("n2")
                .type(NotificationType.APPOINTMENT_SCHEDULED)
                .title("N2")
                .targetUser(targetUser)
                .status(NotificationStatus.PENDING)
                .createdAt(base.minusHours(1))
                .build();

        Notification notif3 = Notification.builder()
                .id("n3")
                .type(NotificationType.APPOINTMENT_CANCELED)
                .title("N3")
                .targetUser(targetUser)
                .status(NotificationStatus.READ)
                .createdAt(base)
                .build();

        when(notificationRepository.findByTargetUserIdOrderByCreatedAtDesc("user-1"))
                .thenReturn(List.of(notif3, notif2, notif1));

        when(notificationMapper.toResponseDTO(notif3))
                .thenReturn(NotificationResponseDTO.builder().id("n3").title("N3").build());
        when(notificationMapper.toResponseDTO(notif2))
                .thenReturn(NotificationResponseDTO.builder().id("n2").title("N2").build());
        when(notificationMapper.toResponseDTO(notif1))
                .thenReturn(NotificationResponseDTO.builder().id("n1").title("N1").build());

        List<NotificationResponseDTO> result = service.execute("user-1");

        assertThat(result).hasSize(3);
        assertThat(result.get(0).getId()).isEqualTo("n3");
        assertThat(result.get(1).getId()).isEqualTo("n2");
        assertThat(result.get(2).getId()).isEqualTo("n1");
    }
}
