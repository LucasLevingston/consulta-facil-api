package com.saudefacil.application.service.clinic;

import com.saudefacil.api.dto.clinic.ClinicMemberDTO;
import com.saudefacil.domain.entity.Clinic;
import com.saudefacil.domain.entity.ClinicMember;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ClinicMapperTest {

    private final ClinicMapper mapper = new ClinicMapper();

    @Test
    void toResponseDTO_listsOnlyMembersWithOpenAccountAndVisibleProfile() {
        ClinicMember active = member("prof-1", ProfessionalProfileStatus.ACTIVE, null);
        ClinicMember closed = member("prof-2", ProfessionalProfileStatus.ACTIVE, LocalDateTime.now());
        ClinicMember hidden = member("prof-3", ProfessionalProfileStatus.REJECTED, null);
        Clinic clinic = Clinic.builder()
                .id("clinic-1")
                .name("Clínica Teste")
                .owner(User.builder().id("owner-1").name("Pessoa Teste").build())
                .members(List.of(active, closed, hidden))
                .build();

        assertThat(mapper.toResponseDTO(clinic).getMembers())
                .extracting(ClinicMemberDTO::getProfessionalProfileId)
                .containsExactly("prof-1");
        assertThat(clinic.getMembers()).hasSize(3);
    }

    private ClinicMember member(String profileId, ProfessionalProfileStatus status, LocalDateTime closedAt) {
        User user = User.builder().id("user-" + profileId).name("Pessoa Teste").deletedAt(closedAt).build();
        return ClinicMember.builder()
                .professionalProfile(ProfessionalProfile.builder().id(profileId).user(user).status(status).build())
                .build();
    }
}
