package com.consultafacil.api.controller;

import com.consultafacil.api.dto.appointment.BusySlotDTO;
import com.consultafacil.application.port.in.appointment.GetBusySlotsUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/appointments")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Appointments", description = "Appointment management endpoints")
public class AppointmentBusySlotController {

    private final GetBusySlotsUseCase getBusySlots;

    @GetMapping("/professional/{professionalId}/busy-slots")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Occupied slots of a professional (no patient data)")
    public ResponseEntity<List<BusySlotDTO>> getBusySlots(
            @PathVariable String professionalId,
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(value = "to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(getBusySlots.execute(professionalId, from, to));
    }
}
