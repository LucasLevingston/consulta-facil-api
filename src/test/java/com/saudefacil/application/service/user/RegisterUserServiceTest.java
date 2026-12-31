package com.saudefacil.application.service.user;

import com.saudefacil.api.dto.user.CreateUserDTO;
import com.saudefacil.api.dto.user.UserResponseDTO;
import com.saudefacil.application.port.in.referral.GetOrCreateReferralCodeUseCase;
import com.saudefacil.application.port.in.wallet.CreateWalletUseCase;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.DuplicateResourceException;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.Gender;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegisterUserServiceTest {

    @Mock
    UserRepositoryPort userRepository;

    @Mock
    PatientProfileRepositoryPort patientProfileRepository;

    @Mock
    PasswordEncoder passwordEncoder;

    @Mock
    CreateWalletUseCase createWalletUseCase;

    @Mock
    GetOrCreateReferralCodeUseCase getOrCreateReferralCodeUseCase;

    @Mock
    UserMapper userMapper;

    @InjectMocks
    RegisterUserService service;

    private CreateUserDTO validDto;
    private User savedUser;

    @BeforeEach
    void setUp() {
        LocalDateTime now = LocalDateTime.now();

        validDto = CreateUserDTO.builder()
                .name("João Silva")
                .email("joao@example.com")
                .password("password123")
                .cpf("31000000567")
                .phone("11999999999")
                .birthDate(LocalDate.of(1990, 5, 15))
                .gender(Gender.MALE)
                .imageUrl("https://example.com/avatar.jpg")
                .build();

        savedUser = User.builder()
                .id("user-1")
                .name("João Silva")
                .email("joao@example.com")
                .password("hashed_password")
                .cpf("31000000567")
                .phone("11999999999")
                .birthDate(LocalDate.of(1990, 5, 15))
                .gender(Gender.MALE)
                .imageUrl("https://example.com/avatar.jpg")
                .role(UserRole.PATIENT)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    @Test
    void execute_validUser_registersSuccessfully() {
        when(userRepository.existsByEmail(validDto.getEmail())).thenReturn(false);
        when(userRepository.existsByCpf(validDto.getCpf())).thenReturn(false);
        when(passwordEncoder.encode(validDto.getPassword())).thenReturn("hashed_password");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        UserResponseDTO expectedResponse = UserResponseDTO.builder()
                .id("user-1")
                .name("João Silva")
                .email("joao@example.com")
                .role(UserRole.PATIENT)
                .phone("11999999999")
                .cpf("31000000567")
                .birthDate(LocalDate.of(1990, 5, 15))
                .gender(Gender.MALE)
                .imageUrl("https://example.com/avatar.jpg")
                .build();

        when(userMapper.toResponseDTO(savedUser)).thenReturn(expectedResponse);

        UserResponseDTO result = service.execute(validDto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("user-1");
        assertThat(result.getName()).isEqualTo("João Silva");
        assertThat(result.getEmail()).isEqualTo("joao@example.com");
        assertThat(result.getRole()).isEqualTo(UserRole.PATIENT);

        verify(userRepository).existsByEmail(validDto.getEmail());
        verify(userRepository).existsByCpf(validDto.getCpf());
        verify(userRepository).save(any(User.class));
        verify(patientProfileRepository).save(any(PatientProfile.class));
        verify(createWalletUseCase).execute("user-1");
        verify(getOrCreateReferralCodeUseCase).execute("user-1");
        verify(userMapper).toResponseDTO(savedUser);
    }

    @Test
    void execute_duplicateEmail_throwsDuplicateResourceException() {
        when(userRepository.existsByEmail(validDto.getEmail())).thenReturn(true);

        assertThatThrownBy(() -> service.execute(validDto))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("User")
                .hasMessageContaining("email")
                .hasMessageContaining(validDto.getEmail());

        verify(userRepository).existsByEmail(validDto.getEmail());
        verify(userRepository, never()).save(any(User.class));
        verify(patientProfileRepository, never()).save(any(PatientProfile.class));
        verify(createWalletUseCase, never()).execute(any());
    }

    @Test
    void execute_duplicateCpf_throwsDuplicateResourceException() {
        when(userRepository.existsByEmail(validDto.getEmail())).thenReturn(false);
        when(userRepository.existsByCpf(validDto.getCpf())).thenReturn(true);

        assertThatThrownBy(() -> service.execute(validDto))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("User")
                .hasMessageContaining("CPF")
                .hasMessageContaining(validDto.getCpf());

        verify(userRepository).existsByEmail(validDto.getEmail());
        verify(userRepository).existsByCpf(validDto.getCpf());
        verify(userRepository, never()).save(any(User.class));
        verify(patientProfileRepository, never()).save(any(PatientProfile.class));
        verify(createWalletUseCase, never()).execute(any());
    }

    @Test
    void execute_invalidCpfCheckDigits_throwsBadRequestBeforeLookups() {
        validDto.setCpf("12345678900");

        assertThatThrownBy(() -> service.execute(validDto))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("CPF inválido");

        verify(userRepository, never()).existsByEmail(any());
        verify(userRepository, never()).existsByCpf(any());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void execute_nullCpf_registersSuccessfully() {
        CreateUserDTO dtoWithoutCpf = CreateUserDTO.builder()
                .name("Jane Doe")
                .email("jane@example.com")
                .password("password123")
                .cpf(null)
                .phone("11988888888")
                .birthDate(LocalDate.of(1992, 3, 20))
                .gender(Gender.FEMALE)
                .build();

        User savedUserWithoutCpf = User.builder()
                .id("user-2")
                .name("Jane Doe")
                .email("jane@example.com")
                .password("hashed_password")
                .cpf(null)
                .phone("11988888888")
                .birthDate(LocalDate.of(1992, 3, 20))
                .gender(Gender.FEMALE)
                .role(UserRole.PATIENT)
                .build();

        when(userRepository.existsByEmail(dtoWithoutCpf.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(dtoWithoutCpf.getPassword())).thenReturn("hashed_password");
        when(userRepository.save(any(User.class))).thenReturn(savedUserWithoutCpf);

        UserResponseDTO expectedResponse = UserResponseDTO.builder()
                .id("user-2")
                .name("Jane Doe")
                .email("jane@example.com")
                .role(UserRole.PATIENT)
                .phone("11988888888")
                .cpf(null)
                .build();

        when(userMapper.toResponseDTO(savedUserWithoutCpf)).thenReturn(expectedResponse);

        UserResponseDTO result = service.execute(dtoWithoutCpf);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("user-2");
        assertThat(result.getCpf()).isNull();

        verify(userRepository).existsByEmail(dtoWithoutCpf.getEmail());
        verify(userRepository, never()).existsByCpf(any());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void execute_encodesPasswordCorrectly() {
        when(userRepository.existsByEmail(validDto.getEmail())).thenReturn(false);
        when(userRepository.existsByCpf(validDto.getCpf())).thenReturn(false);
        when(passwordEncoder.encode(validDto.getPassword())).thenReturn("hashed_password");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        when(userMapper.toResponseDTO(savedUser)).thenReturn(UserResponseDTO.builder()
                .id("user-1")
                .build());

        service.execute(validDto);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User capturedUser = userCaptor.getValue();
        assertThat(capturedUser.getPassword()).isEqualTo("hashed_password");
        verify(passwordEncoder).encode(validDto.getPassword());
    }

    @Test
    void execute_createsPatientProfileForNewUser() {
        when(userRepository.existsByEmail(validDto.getEmail())).thenReturn(false);
        when(userRepository.existsByCpf(validDto.getCpf())).thenReturn(false);
        when(passwordEncoder.encode(validDto.getPassword())).thenReturn("hashed_password");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        when(userMapper.toResponseDTO(savedUser)).thenReturn(UserResponseDTO.builder()
                .id("user-1")
                .build());

        service.execute(validDto);

        ArgumentCaptor<PatientProfile> patientProfileCaptor = ArgumentCaptor.forClass(PatientProfile.class);
        verify(patientProfileRepository).save(patientProfileCaptor.capture());

        PatientProfile capturedProfile = patientProfileCaptor.getValue();
        assertThat(capturedProfile.getUser()).isEqualTo(savedUser);
    }

    @Test
    void execute_createsWalletAndReferralCode() {
        when(userRepository.existsByEmail(validDto.getEmail())).thenReturn(false);
        when(userRepository.existsByCpf(validDto.getCpf())).thenReturn(false);
        when(passwordEncoder.encode(validDto.getPassword())).thenReturn("hashed_password");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        when(userMapper.toResponseDTO(savedUser)).thenReturn(UserResponseDTO.builder()
                .id("user-1")
                .build());

        service.execute(validDto);

        verify(createWalletUseCase).execute("user-1");
        verify(getOrCreateReferralCodeUseCase).execute("user-1");
    }

    @Test
    void execute_setsUserRoleToPatient() {
        when(userRepository.existsByEmail(validDto.getEmail())).thenReturn(false);
        when(userRepository.existsByCpf(validDto.getCpf())).thenReturn(false);
        when(passwordEncoder.encode(validDto.getPassword())).thenReturn("hashed_password");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        when(userMapper.toResponseDTO(savedUser)).thenReturn(UserResponseDTO.builder()
                .id("user-1")
                .role(UserRole.PATIENT)
                .build());

        service.execute(validDto);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User capturedUser = userCaptor.getValue();
        assertThat(capturedUser.getRole()).isEqualTo(UserRole.PATIENT);
    }

    @Test
    void execute_mapsAllUserFields() {
        when(userRepository.existsByEmail(validDto.getEmail())).thenReturn(false);
        when(userRepository.existsByCpf(validDto.getCpf())).thenReturn(false);
        when(passwordEncoder.encode(validDto.getPassword())).thenReturn("hashed_password");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        when(userMapper.toResponseDTO(savedUser)).thenReturn(UserResponseDTO.builder()
                .id("user-1")
                .name("João Silva")
                .email("joao@example.com")
                .phone("11999999999")
                .cpf("31000000567")
                .birthDate(LocalDate.of(1990, 5, 15))
                .gender(Gender.MALE)
                .imageUrl("https://example.com/avatar.jpg")
                .role(UserRole.PATIENT)
                .build());

        service.execute(validDto);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User capturedUser = userCaptor.getValue();
        assertThat(capturedUser.getName()).isEqualTo("João Silva");
        assertThat(capturedUser.getEmail()).isEqualTo("joao@example.com");
        assertThat(capturedUser.getPhone()).isEqualTo("11999999999");
        assertThat(capturedUser.getCpf()).isEqualTo("31000000567");
        assertThat(capturedUser.getBirthDate()).isEqualTo(LocalDate.of(1990, 5, 15));
        assertThat(capturedUser.getGender()).isEqualTo(Gender.MALE);
        assertThat(capturedUser.getImageUrl()).isEqualTo("https://example.com/avatar.jpg");
    }
}
