package com.oliveconnect.platform.controller;

import com.oliveconnect.platform.dto.request.TourneeAvancementRequest;
import com.oliveconnect.platform.dto.request.TourneeRequest;
import com.oliveconnect.platform.dto.response.TourneeResponse;
import com.oliveconnect.platform.entity.enums.StatutTournee;
import com.oliveconnect.platform.service.TourneeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/tournees")
@RequiredArgsConstructor
public class TourneeController {

    private final TourneeService tourneeService;

    @PostMapping
    @PreAuthorize("hasRole('RESPONSABLE_COLLECTE')")
    public ResponseEntity<TourneeResponse> create(@Valid @RequestBody TourneeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tourneeService.create(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RESPONSABLE_COLLECTE', 'RESPONSABLE_LOGISTIQUE', 'ADMINISTRATEUR')")
    public ResponseEntity<Page<TourneeResponse>> list(
            @RequestParam(required = false) StatutTournee statut,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(tourneeService.list(statut, from, to, page, size));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('CHEF_EQUIPE')")
    public ResponseEntity<Page<TourneeResponse>> mine(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(tourneeService.listMine(page, size));
    }

    @GetMapping("/for-farmer")
    @PreAuthorize("hasRole('AGRICULTEUR')")
    public ResponseEntity<Page<TourneeResponse>> forFarmer(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(tourneeService.listForFarmer(page, size));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('RESPONSABLE_COLLECTE', 'RESPONSABLE_LOGISTIQUE', 'CHEF_EQUIPE', 'AGRICULTEUR', 'ADMINISTRATEUR')")
    public ResponseEntity<TourneeResponse> getById(@PathVariable String id) {
        return ResponseEntity.ok(tourneeService.getById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('RESPONSABLE_COLLECTE')")
    public ResponseEntity<TourneeResponse> update(
            @PathVariable String id,
            @Valid @RequestBody TourneeRequest request
    ) {
        return ResponseEntity.ok(tourneeService.update(id, request));
    }

    @PostMapping("/{id}/demarrer")
    @PreAuthorize("hasRole('CHEF_EQUIPE')")
    public ResponseEntity<TourneeResponse> start(@PathVariable String id) {
        return ResponseEntity.ok(tourneeService.start(id));
    }

    @PatchMapping("/{id}/avancement")
    @PreAuthorize("hasRole('CHEF_EQUIPE')")
    public ResponseEntity<TourneeResponse> updateAvancement(
            @PathVariable String id,
            @Valid @RequestBody TourneeAvancementRequest request
    ) {
        return ResponseEntity.ok(tourneeService.updateAvancement(id, request.getQuantiteRecolteeKg()));
    }

    @PostMapping("/{id}/terminer")
    @PreAuthorize("hasRole('CHEF_EQUIPE')")
    public ResponseEntity<TourneeResponse> finish(@PathVariable String id) {
        return ResponseEntity.ok(tourneeService.finish(id));
    }

    @PostMapping("/{id}/annuler")
    @PreAuthorize("hasRole('RESPONSABLE_COLLECTE')")
    public ResponseEntity<TourneeResponse> cancel(@PathVariable String id) {
        return ResponseEntity.ok(tourneeService.cancel(id));
    }
}
