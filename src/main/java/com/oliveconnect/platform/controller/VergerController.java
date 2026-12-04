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

    @GetMapping
    @PreAuthorize("hasAnyRole('AGRICULTEUR', 'RESPONSABLE_COLLECTE', 'ADMINISTRATEUR')")
    public ResponseEntity<List<VergerResponse>> list() {
        return ResponseEntity.ok(vergerService.listAuthorized());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('AGRICULTEUR', 'RESPONSABLE_COLLECTE', 'ADMINISTRATEUR')")
    public ResponseEntity<VergerResponse> getById(@PathVariable String id) {
        return ResponseEntity.ok(vergerService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('AGRICULTEUR')")
    public ResponseEntity<VergerResponse> create(@Valid @RequestBody VergerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(vergerService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('AGRICULTEUR')")
    public ResponseEntity<VergerResponse> update(@PathVariable String id, @Valid @RequestBody VergerRequest request) {
        return ResponseEntity.ok(vergerService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('AGRICULTEUR')")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        vergerService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/maturite")
    @PreAuthorize("hasAnyRole('AGRICULTEUR', 'CHEF_EQUIPE')")
    public ResponseEntity<VergerResponse> reportMaturite(
            @PathVariable String id,
            @Valid @RequestBody MaturiteReportRequest request
    ) {
        return ResponseEntity.ok(vergerService.reportMaturite(id, request));
    }
}
