package com.saudefacil.application.service.user;

import com.saudefacil.core.util.EmailNormalizer;
import com.saudefacil.api.dto.user.CreateUserDTO;
import com.saudefacil.api.dto.user.UserResponseDTO;
import com.saudefacil.application.port.in.wallet.CreateWalletUseCase;
import com.saudefacil.application.port.in.referral.GetOrCreateReferralCodeUseCase;
import com.saudefacil.application.port.in.user.RegisterUserUseCase;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.DuplicateResourceException;
import com.saudefacil.core.util.CpfValidator;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class RegisterUserService implements RegisterUserUseCase {

    private final UserRepositoryPort userRepository;
    private final PatientProfileRepositoryPort patientProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final CreateWalletUseCase createWalletUseCase;
    private final GetOrCreateReferralCodeUseCase getOrCreateReferralCodeUseCase;
    private final UserMapper mapper;

    @Override
    @Transactional
    public UserResponseDTO execute(CreateUserDTO dto) {
        // Checked before any lookup, so an invalid CPF never reaches the repositories.
        if (dto.getCpf() != null && !CpfValidator.isValid(dto.getCpf())) {
            throw new BadRequestException("CPF inválido");
        }
        String email = EmailNormalizer.normalize(dto.getEmail());
        if (userRepository.existsByEmail(email)
                || (!email.equals(dto.getEmail()) && userRepository.existsByEmail(dto.getEmail()))) {
            throw new DuplicateResourceException("User", "email", email);
        }
        if (dto.getCpf() != null && userRepository.existsByCpf(dto.getCpf())) {
            throw new DuplicateResourceException("User", "CPF", dto.getCpf());
        }

        User user = User.builder()
                .name(dto.getName())
                .email(email)
                .password(passwordEncoder.encode(dto.getPassword()))
                .cpf(dto.getCpf())
                .phone(dto.getPhone())
                .birthDate(dto.getBirthDate())
                .gender(dto.getGender())
                .imageUrl(dto.getImageUrl())
                .role(UserRole.PATIENT)
                .build();

        // Consent is recorded only when the client says which text was accepted.
        String termsVersion = dto.getAcceptedTermsVersion();
        if (termsVersion != null && !termsVersion.isBlank()) {
            user.setConsentGivenAt(LocalDateTime.now());
            user.setConsentVersion(termsVersion);
        }

        User savedUser = userRepository.save(user);
        patientProfileRepository.save(PatientProfile.builder().user(savedUser).build());
        createWalletUseCase.execute(savedUser.getId());
        getOrCreateReferralCodeUseCase.execute(savedUser.getId());

        return mapper.toResponseDTO(savedUser);
    }
}
