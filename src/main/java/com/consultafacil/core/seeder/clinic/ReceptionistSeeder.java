package com.consultafacil.core.seeder.clinic;
import com.consultafacil.core.seeder.user.TestUserSeeder;

import com.consultafacil.api.dto.notification.NotificationResponseDTO;
import com.consultafacil.api.dto.receptionist.InviteReceptionistDTO;
import com.consultafacil.application.port.in.clinic.AcceptInviteUseCase;
import com.consultafacil.application.service.clinic.InviteReceptionistService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReceptionistSeeder {

    private final TestUserSeeder testUserSeeder;
    private final InviteReceptionistService inviteReceptionistService;
    private final AcceptInviteUseCase acceptInviteUseCase;

    /** Creates the user, invites it and accepts the invitation as that user, so the seed ends as a receptionist. */
    public void seed(String email, String password, String name, String cpf, String clinicId, String ownerUserId) {
        try {
            String userId = testUserSeeder.createPatient(email, password, name, cpf, "https://i.pravatar.cc/150?img=5");
            InviteReceptionistDTO dto = new InviteReceptionistDTO();
            dto.setEmail(email);
            NotificationResponseDTO invitation = inviteReceptionistService.execute(clinicId, ownerUserId, dto);
            acceptInviteUseCase.execute(invitation.getId(), userId);
            log.info("Recepcionista criada: {}", email);
        } catch (Exception e) {
            log.warn("Erro ao criar recepcionista: {}", e.getMessage());
        }
    }
}
