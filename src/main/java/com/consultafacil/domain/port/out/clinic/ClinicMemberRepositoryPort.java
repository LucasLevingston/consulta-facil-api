package com.consultafacil.domain.port.out.clinic;

import com.consultafacil.domain.entity.ClinicMember;
import com.consultafacil.domain.entity.ClinicMemberId;

import java.util.List;

public interface ClinicMemberRepositoryPort {

    ClinicMember save(ClinicMember member);

    List<ClinicMember> findByClinicId(String clinicId);

    List<ClinicMember> findByProfessionalProfileId(String professionalProfileId);

    boolean existsByClinicIdAndProfessionalProfileId(String clinicId, String professionalProfileId);

    /**
     * True when the professional profile has a membership in an ACTIVE clinic owned by the given user
     * (owner user id). Pending invitations do not count.
     */
    boolean isMemberOfClinicOwnedBy(String professionalProfileId, String ownerUserId);

    void deleteById(ClinicMemberId id);
}
