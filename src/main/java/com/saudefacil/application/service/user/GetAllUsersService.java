package com.saudefacil.application.service.user;

import com.saudefacil.api.dto.user.UserResponseDTO;
import com.saudefacil.application.port.in.user.GetAllUsersUseCase;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class GetAllUsersService implements GetAllUsersUseCase {

    private final UserRepositoryPort userRepository;
    private final UserMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public Page<UserResponseDTO> execute(int page, int size, UserRole role, String q) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        String pattern = likePattern(q);
        Page<User> users;
        if (pattern == null) {
            users = role != null
                    ? userRepository.findActiveUsersByRole(role, pageable)
                    : userRepository.findActiveUsers(pageable);
        } else {
            users = role != null
                    ? userRepository.searchActiveUsersByRole(role, pattern, pageable)
                    : userRepository.searchActiveUsers(pattern, pageable);
        }
        return users.map(mapper::toResponseDTO);
    }

    /** Lower-cased, trimmed term with LIKE wildcards escaped by '!', wrapped in %; null when there is no text. */
    private static String likePattern(String q) {
        if (q == null || q.isBlank()) {
            return null;
        }
        String escaped = q.trim().toLowerCase(Locale.ROOT)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + escaped + "%";
    }
}
