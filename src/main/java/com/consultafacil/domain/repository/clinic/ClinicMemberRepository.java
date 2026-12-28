package com.consultafacil.domain.repository.clinic;

import com.consultafacil.domain.entity.ClinicMember;
import com.consultafacil.domain.entity.ClinicMemberId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ClinicMemberRepository extends JpaRepository<ClinicMember, ClinicMemberId> {

    List<ClinicMember> findByClinicId(String clinicId);

    List<ClinicMember> findByProfessionalProfileId(String professionalProfileId);

    boolean existsByClinicIdAndProfessionalProfileId(String clinicId, String professionalProfileId);

    // A membership row exists only once the invite was accepted (or the owner added the professional
    // directly); pending invitations are Notifications and create no row.
    @Query("""
            SELECT COUNT(m) FROM ClinicMember m
            WHERE m.professionalProfile.id = :professionalProfileId
            AND m.clinic.owner.id = :ownerUserId
            AND m.clinic.status = 'ACTIVE'
            """)
    long countMembershipsInClinicsOwnedBy(
            @Param("professionalProfileId") String professionalProfileId,
            @Param("ownerUserId") String ownerUserId);
}
