package com.oliveconnect.platform.controller;

import com.oliveconnect.platform.dto.request.CreateStaffUserRequest;
import com.oliveconnect.platform.dto.request.UpdateStatutCompteRequest;
import com.oliveconnect.platform.dto.response.UtilisateurResponse;
import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutCompte;
import com.oliveconnect.platform.service.AdminUtilisateurService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/utilisateurs")
@PreAuthorize("hasRole('ADMINISTRATEUR')")
@RequiredArgsConstructor
public class AdminUtilisateurController {

    private final AdminUtilisateurService adminUtilisateurService;

    @GetMapping
    public ResponseEntity<List<UtilisateurResponse>> list(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) StatutCompte statut
    ) {
        return ResponseEntity.ok(adminUtilisateurService.listUsers(role, statut));
    }

    @PostMapping
    public ResponseEntity<UtilisateurResponse> create(@Valid @RequestBody CreateStaffUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminUtilisateurService.createUser(request));
    }

    @PatchMapping("/{id}/statut")
    public ResponseEntity<UtilisateurResponse> updateStatut(
            @PathVariable String id,
            @Valid @RequestBody UpdateStatutCompteRequest request
    ) {
        return ResponseEntity.ok(adminUtilisateurService.updateStatut(id, request.getStatutCompte()));
    }
}
