
package com.oliveconnect.platform.controller;

import com.oliveconnect.platform.dto.request.MaturiteReportRequest;
import com.oliveconnect.platform.dto.request.VergerRequest;
import com.oliveconnect.platform.dto.response.VergerResponse;
import com.oliveconnect.platform.service.VergerService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vergers")
@RequiredArgsConstructor
public class VergerController {

    private final VergerService vergerService;

    /**
     * Liste les vergers accessibles à l'utilisateur connecté.
     *
     * AGRICULTEUR :
     * Uniquement ses propres vergers (filtrage obligatoire dans le service).
     *
     * RESPONSABLE :
     * Accès selon les règles métier et le type de responsable.
     *
     * ADMINISTRATEUR :
     * Accès de supervision.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('AGRICULTEUR', 'RESPONSABLE', 'ADMINISTRATEUR')")
    public ResponseEntity<List<VergerResponse>> list() {
        return ResponseEntity.ok(vergerService.listAuthorized());
    }

    /**
     * Consulte un verger par son identifiant.
     * Le service doit vérifier les droits d'accès au verger.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('AGRICULTEUR', 'RESPONSABLE', 'ADMINISTRATEUR')")
    public ResponseEntity<VergerResponse> getById(
            @PathVariable String id
    ) {
        return ResponseEntity.ok(vergerService.getById(id));
    }

    /**
     * Création d'un verger par un agriculteur.
     */
    @PostMapping
    @PreAuthorize("hasRole('AGRICULTEUR')")
    public ResponseEntity<VergerResponse> create(
            @Valid @RequestBody VergerRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(vergerService.create(request));
    }

    /**
     * Modification d'un verger par son agriculteur.
     * Le service doit vérifier la propriété du verger.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('AGRICULTEUR')")
    public ResponseEntity<VergerResponse> update(
            @PathVariable String id,
            @Valid @RequestBody VergerRequest request
    ) {
        return ResponseEntity.ok(vergerService.update(id, request));
    }

    /**
     * Suppression d'un verger par son agriculteur.
     * Le service doit vérifier la propriété du verger.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('AGRICULTEUR')")
    public ResponseEntity<Void> delete(
            @PathVariable String id
    ) {
        vergerService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Déclaration de la maturité d'un verger.
     * Accessible à l'agriculteur et aux responsables.
     *
     * Le service doit vérifier le type de responsable autorisé
     * et les droits sur le verger concerné.
     */
    @PostMapping("/{id}/maturite")
    @PreAuthorize("hasAnyRole('AGRICULTEUR', 'RESPONSABLE')")
    public ResponseEntity<VergerResponse> reportMaturite(
            @PathVariable String id,
            @Valid @RequestBody MaturiteReportRequest request
    ) {
        return ResponseEntity.ok(
                vergerService.reportMaturite(id, request)
        );
    }
}
