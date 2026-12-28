package com.consultafacil.api.controller;

import com.consultafacil.api.dto.user.CreateUserDTO;
import com.consultafacil.domain.entity.Clinic;
import com.consultafacil.domain.entity.ClinicMember;
import com.consultafacil.domain.entity.ClinicMemberId;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.Gender;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.repository.clinic.ClinicMemberRepository;
import com.consultafacil.domain.repository.clinic.ClinicRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * GET /appointments/professional/{profileId} for clinic owners.
 * Owner A (base doctor, {@code adminToken}) owns clinic 1 with an accepted member B and a pending
 * invitee C. Owner B owns clinic 2 with an accepted member E. Accepted members are granted access
 * only by their clinic's owner; pending invites and plain members grant nothing.
 */
class ClinicOwnerAppointmentAccessIntegrationTest extends AppointmentControllerIntegrationTestBase {

    private static final String PASSWORD = "pass12345";

    @Autowired private ClinicRepository clinicRepository;
    @Autowired private ClinicMemberRepository clinicMemberRepository;

    private String memberBProfileId;
    private String memberBToken;
    private String pendingCProfileId;
    private String pendingCToken;
    private String memberEProfileId;
    private String memberEToken;
    private String clinic1Id;
    private String clinic2Id;

    @BeforeEach
    void setUpClinics() throws Exception {
        clinic1Id = createClinic("Clínica Centro", professionalProfileId).getId();
        memberBProfileId = registerProfessional("member.b@example.com", "40000000002", "11900000002");
        memberBToken = login("member.b@example.com", PASSWORD);
        inviteAndAccept(clinic1Id, memberBProfileId, adminToken, memberBToken);

        pendingCProfileId = registerProfessional("pending.c@example.com", "40000000003", "11900000003");
        pendingCToken = login("pending.c@example.com", PASSWORD);
        invite(clinic1Id, pendingCProfileId, adminToken);

        clinic2Id = createClinic("Clínica Norte", memberBProfileId).getId();
        memberEProfileId = registerProfessional("member.e@example.com", "40000000005", "11900000005");
        memberEToken = login("member.e@example.com", PASSWORD);
        inviteAndAccept(clinic2Id, memberEProfileId, memberBToken, memberEToken);
    }

    @Test
    void owner_canListAcceptedMemberOfOwnClinic() throws Exception {
        mockMvc.perform(get("/appointments/professional/" + memberBProfileId)
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void owner_cannotListPendingInvitee_untilInviteIsAccepted() throws Exception {
        mockMvc.perform(get("/appointments/professional/" + pendingCProfileId)
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());

        acceptPendingInvite(pendingCToken);

        mockMvc.perform(get("/appointments/professional/" + pendingCProfileId)
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void owner_cannotListMemberOfAnotherOwnersClinic() throws Exception {
        mockMvc.perform(get("/appointments/professional/" + memberEProfileId)
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void ownerOfSecondClinic_canListItsAcceptedMember() throws Exception {
        mockMvc.perform(get("/appointments/professional/" + memberEProfileId)
                .header("Authorization", "Bearer " + memberBToken))
                .andExpect(status().isOk());
    }

    @Test
    void plainMember_cannotListOwnerOfSameClinic() throws Exception {
        // E is a plain member of clinic 2; B is clinic 2's owner (same clinic, not owner).
        mockMvc.perform(get("/appointments/professional/" + memberBProfileId)
                .header("Authorization", "Bearer " + memberEToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void memberOfClinicOne_cannotListOwnerOfClinicOne() throws Exception {
        // B is a plain member of clinic 1 (owned by A); membership does not confer owner rights.
        mockMvc.perform(get("/appointments/professional/" + professionalProfileId)
                .header("Authorization", "Bearer " + memberBToken))
                .andExpect(status().isForbidden());
    }

    // ── helpers ───────────────────────────────────────────────────────────

    private Clinic createClinic(String name, String ownerProfileId) {
        ProfessionalProfile ownerProfile = professionalProfileRepository.findById(ownerProfileId).orElseThrow();
        User owner = ownerProfile.getUser();
        Clinic clinic = clinicRepository.saveAndFlush(Clinic.builder().name(name).owner(owner).build());
        clinicMemberRepository.saveAndFlush(ClinicMember.builder()
                .id(new ClinicMemberId(clinic.getId(), ownerProfileId))
                .clinic(clinic)
                .professionalProfile(ownerProfile)
                .role("OWNER")
                .build());
        return clinic;
    }

    private String registerProfessional(String email, String cpf, String phone) throws Exception {
        String userId = register(CreateUserDTO.builder()
                .name("Professional " + email).email(email).password(PASSWORD)
                .cpf(cpf).phone(phone)
                .birthDate(LocalDate.of(1980, 1, 1)).gender(Gender.FEMALE).build());
        User user = userRepository.findById(userId).orElseThrow();
        user.setRole(UserRole.PROFESSIONAL);
        userRepository.saveAndFlush(user);
        return professionalProfileRepository.saveAndFlush(ProfessionalProfile.builder()
                .user(user).specialty(Specialty.NEUROLOGIA).licenseNumber("CRM-" + cpf).build()).getId();
    }

    private void invite(String clinicId, String profileId, String ownerToken) throws Exception {
        mockMvc.perform(post("/clinics/" + clinicId + "/invites/" + profileId)
                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());
    }

    private void acceptPendingInvite(String targetToken) throws Exception {
        String body = mockMvc.perform(get("/notifications/me")
                .header("Authorization", "Bearer " + targetToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String notificationId = objectMapper.readTree(body).get(0).get("id").asText();
        mockMvc.perform(put("/notifications/" + notificationId + "/accept")
                .header("Authorization", "Bearer " + targetToken))
                .andExpect(status().isOk());
    }

    private void inviteAndAccept(String clinicId, String profileId, String ownerToken, String targetToken)
            throws Exception {
        invite(clinicId, profileId, ownerToken);
        acceptPendingInvite(targetToken);
    }
}
