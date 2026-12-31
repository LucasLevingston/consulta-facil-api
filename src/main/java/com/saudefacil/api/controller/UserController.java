package com.saudefacil.api.controller;

import com.saudefacil.api.dto.user.UpdateNotificationPreferencesDTO;
import com.saudefacil.api.dto.user.UserDataExportDTO;
import com.saudefacil.api.dto.user.UserResponseDTO;
import com.saudefacil.application.port.in.user.AnonymizeUserUseCase;
import com.saudefacil.application.port.in.user.DeleteUserUseCase;
import com.saudefacil.application.port.in.user.ExportUserDataUseCase;
import com.saudefacil.application.port.in.user.GetAllUsersUseCase;
import com.saudefacil.application.port.in.user.GetUserByIdUseCase;
import com.saudefacil.application.port.in.user.UpdateNotificationPreferencesUseCase;
import com.saudefacil.application.port.in.user.UploadAvatarUseCase;
import com.saudefacil.core.security.CustomUserDetails;
import com.saudefacil.domain.enums.UserRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "User management endpoints")
public class UserController {

    private final GetAllUsersUseCase getAllUsers;
    private final GetUserByIdUseCase getUserById;
    private final UploadAvatarUseCase uploadAvatar;
    private final DeleteUserUseCase deleteUser;
    private final UpdateNotificationPreferencesUseCase updateNotificationPreferences;
    private final AnonymizeUserUseCase anonymizeUser;
    private final ExportUserDataUseCase exportUserData;

    @GetMapping
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("@adminPolicy.canAdminListUsers(authentication)")
    @Operation(summary = "List all users (admin only)")
    public ResponseEntity<Page<UserResponseDTO>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) String q) {
        return ResponseEntity.ok(getAllUsers.execute(page, size, role, q));
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("@adminPolicy.canViewUserProfile(authentication)")
    @Operation(summary = "Get current user")
    public ResponseEntity<UserResponseDTO> getCurrentUser(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(getUserById.execute(userDetails.getUserId()));
    }

    @PatchMapping("/me/notification-preferences")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("@adminPolicy.canViewUserProfile(authentication)")
    @Operation(summary = "Update my notification preferences (WhatsApp opt-out)")
    public ResponseEntity<UserResponseDTO> updateMyNotificationPreferences(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateNotificationPreferencesDTO preferences) {
        return ResponseEntity.ok(updateNotificationPreferences.execute(userDetails.getUserId(), preferences));
    }

    @GetMapping("/{userId}")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("@adminPolicy.canAdminListUsers(authentication)")
    @Operation(summary = "Get user by ID")
    public ResponseEntity<UserResponseDTO> getUserById(@PathVariable String userId) {
        return ResponseEntity.ok(getUserById.execute(userId));
    }

    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("@adminPolicy.canUpdateUserProfile(authentication)")
    @Operation(summary = "Upload avatar do usuário autenticado")
    public ResponseEntity<UserResponseDTO> uploadAvatar(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam MultipartFile file) {
        return ResponseEntity.ok(uploadAvatar.execute(userDetails.getUserId(), file));
    }

    @DeleteMapping("/{userId}")
    @PreAuthorize("@adminPolicy.canAdminUpdateUser(authentication)")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Delete user")
    public ResponseEntity<Void> deleteUser(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable String userId) {
        deleteUser.execute(userId, userDetails.getUserId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("@adminPolicy.canViewUserProfile(authentication)")
    @Operation(summary = "Anonymize own account (LGPD right to erasure)")
    public ResponseEntity<Void> anonymizeMe(@AuthenticationPrincipal CustomUserDetails userDetails) {
        anonymizeUser.execute(userDetails.getUserId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me/data-export")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("@adminPolicy.canViewUserProfile(authentication)")
    @Operation(summary = "Export own personal data (LGPD right to portability)")
    public ResponseEntity<UserDataExportDTO> exportMyData(@AuthenticationPrincipal CustomUserDetails userDetails) {
        UserDataExportDTO export = exportUserData.execute(userDetails.getUserId());
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"my-data.json\"")
                .body(export);
    }
}
