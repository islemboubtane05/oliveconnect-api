package com.oliveconnect.platform.controller;

import com.oliveconnect.platform.dto.request.ReceptionRequest;
import com.oliveconnect.platform.dto.request.UpdateCapaciteRequest;
import com.oliveconnect.platform.dto.response.ReceptionResponse;
import com.oliveconnect.platform.service.PressoirService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/pressoir")
@RequiredArgsConstructor
public class PressoirController {

    private final PressoirService pressoirService;

    @PostMapping("/receptions")
    @PreAuthorize("hasRole('RESPONSABLE_PRESSOIR')")
    public ResponseEntity<ReceptionResponse> createReception(@Valid @RequestBody ReceptionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pressoirService.createReception(request));
    }

    @GetMapping("/receptions")
    @PreAuthorize("hasAnyRole('RESPONSABLE_PRESSOIR', 'RESPONSABLE_COLLECTE', 'ADMINISTRATEUR')")
    public ResponseEntity<List<ReceptionResponse>> listReceptions(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to
    ) {
        return ResponseEntity.ok(pressoirService.listReceptions(from, to));
    }

    @GetMapping("/capacite")
    @PreAuthorize("hasAnyRole('RESPONSABLE_PRESSOIR', 'RESPONSABLE_COLLECTE')")
    public ResponseEntity<Map<String, Object>> getCapacite() {
        return ResponseEntity.ok(pressoirService.getCapacite());
    }

    @PutMapping("/capacite")
    @PreAuthorize("hasRole('RESPONSABLE_PRESSOIR')")
    public ResponseEntity<Map<String, Object>> updateCapacite(@Valid @RequestBody UpdateCapaciteRequest request) {
        return ResponseEntity.ok(pressoirService.updateCapacite(request.getCapaciteDisponible()));
    }
}
