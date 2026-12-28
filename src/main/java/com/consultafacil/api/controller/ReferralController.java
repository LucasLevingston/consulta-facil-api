package com.consultafacil.api.controller;

import com.consultafacil.api.dto.billing.referral.ReferralCodeDTO;
import com.consultafacil.api.dto.billing.referral.ReferralDTO;
import com.consultafacil.api.dto.billing.referral.ReferralStatsDTO;
import com.consultafacil.application.port.in.referral.GetAllReferralsUseCase;
import com.consultafacil.application.port.in.referral.GetUserReferralStatsUseCase;
import com.consultafacil.application.port.in.referral.RegenerateReferralCodeUseCase;
import com.consultafacil.application.port.in.referral.RegisterReferralUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import com.consultafacil.core.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class ReferralController {

    private final GetUserReferralStatsUseCase getUserReferralStatsUseCase;
    private final RegenerateReferralCodeUseCase regenerateReferralCodeUseCase;
    private final RegisterReferralUseCase registerReferralUseCase;
    private final GetAllReferralsUseCase getAllReferralsUseCase;

    @GetMapping("/referrals/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ReferralStatsDTO> myStats(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(getUserReferralStatsUseCase.execute(userDetails.getUserId()));
    }

    @PostMapping("/referrals/me/regenerate")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ReferralCodeDTO> regenerate(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(regenerateReferralCodeUseCase.execute(userDetails.getUserId()));
    }

    @PostMapping("/referrals/register")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> register(@RequestBody Map<String, String> body, @AuthenticationPrincipal CustomUserDetails userDetails) {
        registerReferralUseCase.execute(userDetails.getUserId(), body.get("code"));
        return ResponseEntity.ok().build();
    }

    @GetMapping("/admin/billing/referrals")
    @PreAuthorize("@adminPolicy.canManageReferrals(authentication)")
    public ResponseEntity<List<ReferralDTO>> adminListAll() {
        return ResponseEntity.ok(getAllReferralsUseCase.execute());
    }
}
