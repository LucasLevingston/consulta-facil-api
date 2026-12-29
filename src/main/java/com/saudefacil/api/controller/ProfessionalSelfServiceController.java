package com.saudefacil.api.controller;

import com.saudefacil.api.dto.analytics.professional.ProfessionalAnalyticsDTO;
import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.application.port.in.analytics.GetProfessionalAnalyticsUseCase;
import com.saudefacil.api.dto.professional.UpdateBioDTO;
import com.saudefacil.api.dto.professional.UpdatePaymentSettingsDTO;
import com.saudefacil.api.dto.professional.UpdateSocialLinksDTO;
import com.saudefacil.application.port.in.professional.profile.SetConsultationPriceUseCase;
import com.saudefacil.application.port.in.professional.profile.UpdateBioUseCase;
import com.saudefacil.application.port.in.billing.UpdatePaymentSettingsUseCase;
import com.saudefacil.application.port.in.professional.profile.UpdateSocialLinksUseCase;
import com.saudefacil.core.security.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/professionals/me")
@RequiredArgsConstructor
@Tag(name = "Professionals", description = "Professional self-service endpoints")
public class ProfessionalSelfServiceController {

    private final SetConsultationPriceUseCase setConsultationPriceUseCase;
    private final UpdatePaymentSettingsUseCase updatePaymentSettingsUseCase;
    private final UpdateBioUseCase updateBioUseCase;
    private final UpdateSocialLinksUseCase updateSocialLinksUseCase;
    private final GetProfessionalAnalyticsUseCase getProfessionalAnalyticsUseCase;

    @PutMapping("/consultation-price")
    @PreAuthorize("@carePolicy.canManageProfessionalSchedule(authentication)")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Set my consultation price")
    public ResponseEntity<ProfessionalResponseDTO> setConsultationPrice(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestBody Map<String, BigDecimal> body) {
        return ResponseEntity.ok(setConsultationPriceUseCase.execute(userDetails.getUserId(), body.get("price")));
    }

    @PutMapping("/payment-settings")
    @PreAuthorize("@carePolicy.canManageProfessionalSchedule(authentication)")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Update my payment settings (accepted methods and timing)")
    public ResponseEntity<ProfessionalResponseDTO> updatePaymentSettings(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdatePaymentSettingsDTO dto) {
        return ResponseEntity.ok(updatePaymentSettingsUseCase.execute(userDetails.getUserId(), dto));
    }

    @PatchMapping("/bio")
    @PreAuthorize("@carePolicy.canManageProfessionalSchedule(authentication)")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Update my bio")
    public ResponseEntity<ProfessionalResponseDTO> updateBio(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateBioDTO dto) {
        return ResponseEntity.ok(updateBioUseCase.execute(userDetails.getUserId(), dto));
    }

    @PatchMapping("/social-links")
    @PreAuthorize("@carePolicy.canManageProfessionalSchedule(authentication)")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Update my social media links")
    public ResponseEntity<ProfessionalResponseDTO> updateSocialLinks(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateSocialLinksDTO dto) {
        return ResponseEntity.ok(updateSocialLinksUseCase.execute(userDetails.getUserId(), dto));
    }

    @GetMapping("/analytics")
    @PreAuthorize("@carePolicy.canViewOwnProfessionalProfile(authentication)")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "My analytics: revenue, appointments, ratings and top services (period: 30d, 90d or 12m)")
    public ResponseEntity<ProfessionalAnalyticsDTO> getMyAnalytics(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(defaultValue = "30d") String period) {
        return ResponseEntity.ok(getProfessionalAnalyticsUseCase.execute(userDetails.getUserId(), period));
    }
}
