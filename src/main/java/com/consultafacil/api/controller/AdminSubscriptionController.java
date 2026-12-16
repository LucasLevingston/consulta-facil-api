package com.consultafacil.api.controller;

import com.consultafacil.api.dto.subscription.AdminSubscriptionResponseDTO;
import com.consultafacil.application.port.in.subscription.AdminCancelSubscriptionUseCase;
import com.consultafacil.application.port.in.subscription.ListAdminSubscriptionsUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/subscriptions")
@RequiredArgsConstructor
@Tag(name = "Admin Subscriptions", description = "Admin subscription management")
public class AdminSubscriptionController {

    private final ListAdminSubscriptionsUseCase listAdminSubscriptions;
    private final AdminCancelSubscriptionUseCase adminCancelSubscription;

    @GetMapping
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("@adminPolicy.canManagePlans(authentication)")
    @Operation(summary = "List all subscriptions")
    public ResponseEntity<List<AdminSubscriptionResponseDTO>> listAll() {
        return ResponseEntity.ok(listAdminSubscriptions.execute());
    }

    @PatchMapping("/{id}/cancel")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("@adminPolicy.canManagePlans(authentication)")
    @Operation(summary = "Cancel a subscription by ID")
    public ResponseEntity<Void> cancel(@PathVariable String id) {
        adminCancelSubscription.execute(id);
        return ResponseEntity.noContent().build();
    }
}
