
package com.oliveconnect.platform.controller;

import com.oliveconnect.platform.dto.request.DeclarationRequest;
import com.oliveconnect.platform.dto.request.RejectDeclarationRequest;
import com.oliveconnect.platform.dto.request.UpdateDeclarationRequest;
import com.oliveconnect.platform.dto.response.DeclarationResponse;
import com.oliveconnect.platform.entity.enums.StatutDeclaration;
import com.oliveconnect.platform.entity.enums.TypeDeclaration;
import com.oliveconnect.platform.service.DeclarationService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Gestion des déclarations de récolte.
 *
 * AGRICULTEUR :
 * Création, consultation, modification et annulation
 * de ses propres déclarations.
 *
 * RESPONSABLE :
 * Consultation, validation et rejet selon le sous-type
 * RESPONSABLE_COLLECTE.
 */
@RestController
@RequestMapping("/api/declarations")
@RequiredArgsConstructor
public class DeclarationController {

    private final DeclarationService declarationService;

    /**
     * Création d'une déclaration par un agriculteur.
     *
     * Le service doit vérifier que le verger appartient
     * à l'agriculteur connecté (RG-01).
     */
    @PostMapping
    @PreAuthorize("hasRole('AGRICULTEUR')")
    public ResponseEntity<DeclarationResponse> create(
            @Valid @RequestBody DeclarationRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(declarationService.create(request));
    }

    /**
     * Consultation des déclarations de l'agriculteur connecté.
     */
    @GetMapping("/mine")
    @PreAuthorize("hasRole('AGRICULTEUR')")
    public ResponseEntity<Page<DeclarationResponse>> listMine(
            @RequestParam(required = false) StatutDeclaration statut,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(
                declarationService.listMine(statut, page, size)
        );
    }

    /**
     * Consultation des déclarations par le responsable de collecte.
     *
     * Le service doit vérifier le sous-type RESPONSABLE_COLLECTE.
     */
    @GetMapping
    @PreAuthorize("hasRole('RESPONSABLE')")
    public ResponseEntity<Page<DeclarationResponse>> listForRc(
            @RequestParam(required = false) StatutDeclaration statut,
            @RequestParam(required = false) TypeDeclaration type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(
                declarationService.listForResponsable(
                        statut, type, page, size
                )
        );
    }

    /**
     * Consultation d'une déclaration.
     *
     * Le service doit vérifier que l'agriculteur est propriétaire
     * de la déclaration ou que le responsable est autorisé.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('AGRICULTEUR', 'RESPONSABLE', 'ADMINISTRATEUR')")
    public ResponseEntity<DeclarationResponse> getById(
            @PathVariable String id
    ) {
        return ResponseEntity.ok(
                declarationService.getById(id)
        );
    }

    /**
     * Modification d'une déclaration par son agriculteur.
     *
     * Le service doit interdire la modification si la tournée
     * associée est déjà EN_COURS (RG-02).
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('AGRICULTEUR')")
    public ResponseEntity<DeclarationResponse> update(
            @PathVariable String id,
            @Valid @RequestBody UpdateDeclarationRequest request
    ) {
        return ResponseEntity.ok(
                declarationService.update(id, request)
        );
    }

    /**
     * Annulation d'une déclaration par son agriculteur.
     *
     * Le service doit vérifier la propriété et le statut de la tournée.
     */
    @PostMapping("/{id}/annuler")
    @PreAuthorize("hasRole('AGRICULTEUR')")
    public ResponseEntity<DeclarationResponse> cancel(
            @PathVariable String id
    ) {
        return ResponseEntity.ok(
                declarationService.cancel(id)
        );
    }

    /**
     * Validation par le responsable de collecte.
     *
     * Le service doit vérifier le sous-type RESPONSABLE_COLLECTE
     * et historiser la transition d'état (RG-03).
     */
    @PostMapping("/{id}/valider")
    @PreAuthorize("hasRole('RESPONSABLE')")
    public ResponseEntity<DeclarationResponse> validate(
            @PathVariable String id
    ) {
        return ResponseEntity.ok(
                declarationService.validate(id)
        );
    }

    /**
     * Rejet par le responsable de collecte.
     *
     * Le service doit vérifier le sous-type RESPONSABLE_COLLECTE.
     */
    @PostMapping("/{id}/rejeter")
    @PreAuthorize("hasRole('RESPONSABLE')")
    public ResponseEntity<DeclarationResponse> reject(
            @PathVariable String id,
            @Valid @RequestBody RejectDeclarationRequest request
    ) {
        return ResponseEntity.ok(
                declarationService.reject(id, request.getMotif())
        );
    }
}
