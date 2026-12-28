package com.saudefacil.application.port.in.clinic;

import com.saudefacil.api.dto.notification.NotificationResponseDTO;
import com.saudefacil.api.dto.receptionist.InviteReceptionistDTO;

public interface InviteReceptionistUseCase {

    /** Creates a pending RECEPTIONIST_INVITE for the invitee; the role changes only when they accept. */
    NotificationResponseDTO execute(String clinicId, String ownerUserId, InviteReceptionistDTO dto);
}
