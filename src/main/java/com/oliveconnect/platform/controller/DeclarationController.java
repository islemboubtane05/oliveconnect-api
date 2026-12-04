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

@RestController
@RequestMapping("/api/declarations")
@RequiredArgsConstructor
public class DeclarationController {

    private final DeclarationService declarationService;

    @PostMapping
    @PreAuthorize("hasRole('AGRICULTEUR')")
    public ResponseEntity<DeclarationResponse> create(@Valid @RequestBody DeclarationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(declarationService.create(request));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('AGRICULTEUR')")
    public ResponseEntity<Page<DeclarationResponse>> listMine(
            @RequestParam(required = false) StatutDeclaration statut,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(declarationService.listMine(statut, page, size));
    }

    @GetMapping
    @PreAuthorize("hasRole('RESPONSABLE_COLLECTE')")
    public ResponseEntity<Page<DeclarationResponse>> listForRc(
            @RequestParam(required = false) StatutDeclaration statut,
            @RequestParam(required = false) TypeDeclaration type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(declarationService.listForResponsable(statut, type, page, size));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('AGRICULTEUR', 'RESPONSABLE_COLLECTE', 'ADMINISTRATEUR')")
    public ResponseEntity<DeclarationResponse> getById(@PathVariable String id) {
        return ResponseEntity.ok(declarationService.getById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('AGRICULTEUR')")
    public ResponseEntity<DeclarationResponse> update(
            @PathVariable String id,
            @Valid @RequestBody UpdateDeclarationRequest request
    ) {
        return ResponseEntity.ok(declarationService.update(id, request));
    }

    @PostMapping("/{id}/annuler")
    @PreAuthorize("hasRole('AGRICULTEUR')")
    public ResponseEntity<DeclarationResponse> cancel(@PathVariable String id) {
        return ResponseEntity.ok(declarationService.cancel(id));
    }

    @PostMapping("/{id}/valider")
    @PreAuthorize("hasRole('RESPONSABLE_COLLECTE')")
    public ResponseEntity<DeclarationResponse> validate(@PathVariable String id) {
        return ResponseEntity.ok(declarationService.validate(id));
    }

    @PostMapping("/{id}/rejeter")
    @PreAuthorize("hasRole('RESPONSABLE_COLLECTE')")
    public ResponseEntity<DeclarationResponse> reject(
            @PathVariable String id,
            @Valid @RequestBody RejectDeclarationRequest request
    ) {
        return ResponseEntity.ok(declarationService.reject(id, request.getMotif()));
    }
}
