package com.saudefacil.application.port.in.clinic;

public interface RemoveClinicMemberUseCase {

    void execute(String clinicId, String professionalProfileId, String requesterId);
}
