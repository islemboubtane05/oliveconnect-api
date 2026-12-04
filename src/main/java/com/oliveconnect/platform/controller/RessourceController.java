package com.oliveconnect.platform.controller;

import com.oliveconnect.platform.dto.request.RessourceRequest;
import com.oliveconnect.platform.dto.request.UpdateRessourceStatutRequest;
import com.oliveconnect.platform.dto.response.RessourceResponse;
import com.oliveconnect.platform.entity.Tournee;
import com.oliveconnect.platform.entity.enums.StatutRessource;
import com.oliveconnect.platform.entity.enums.TypeRessource;
import com.oliveconnect.platform.service.RessourceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/ressources")
@RequiredArgsConstructor
public class RessourceController {

    private final RessourceService ressourceService;

    @GetMapping
    @PreAuthorize("hasAnyRole('RESPONSABLE_LOGISTIQUE', 'RESPONSABLE_COLLECTE', 'ADMINISTRATEUR')")
    public ResponseEntity<List<RessourceResponse>> list(
            @RequestParam(required = false) TypeRessource type,
            @RequestParam(required = false) StatutRessource statut
    ) {
        return ResponseEntity.ok(ressourceService.list(type, statut));
    }

    @PostMapping
    @PreAuthorize("hasRole('RESPONSABLE_LOGISTIQUE')")
    public ResponseEntity<RessourceResponse> create(@Valid @RequestBody RessourceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ressourceService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('RESPONSABLE_LOGISTIQUE')")
    public ResponseEntity<RessourceResponse> update(
            @PathVariable String id,
            @Valid @RequestBody RessourceRequest request
    ) {
        return ResponseEntity.ok(ressourceService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('RESPONSABLE_LOGISTIQUE')")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        ressourceService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/statut")
    @PreAuthorize("hasRole('RESPONSABLE_LOGISTIQUE')")
    public ResponseEntity<RessourceResponse> updateStatut(
            @PathVariable String id,
            @Valid @RequestBody UpdateRessourceStatutRequest request
    ) {
        return ResponseEntity.ok(ressourceService.updateStatut(id, request.getStatut()));
    }

    @GetMapping("/calendrier")
    @PreAuthorize("hasAnyRole('RESPONSABLE_LOGISTIQUE', 'RESPONSABLE_COLLECTE')")
    public ResponseEntity<List<Tournee>> calendrier(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) String ressourceId,
            @RequestParam(required = false) TypeRessource type
    ) {
        return ResponseEntity.ok(ressourceService.calendrier(from, to, ressourceId, type));
    }
}
