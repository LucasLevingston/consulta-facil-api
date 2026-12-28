package com.saudefacil.api.controller;

import com.saudefacil.api.dto.billing.commission.ReferralCommissionDTO;
import com.saudefacil.application.port.in.commission.GetAllCommissionsUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class CommissionController {

    private final GetAllCommissionsUseCase getAllCommissionsUseCase;

    @GetMapping("/admin/billing/commissions")
    @PreAuthorize("@adminPolicy.canManageReferrals(authentication)")
    public ResponseEntity<List<ReferralCommissionDTO>> listAll() {
        return ResponseEntity.ok(getAllCommissionsUseCase.execute());
    }
}
