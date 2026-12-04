package com.oliveconnect.platform.controller;

import com.oliveconnect.platform.service.ExternalImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/import")
@PreAuthorize("hasRole('ADMINISTRATEUR')")
@RequiredArgsConstructor
public class AdminImportController {

    private final ExternalImportService externalImportService;

    @PostMapping
    public ResponseEntity<Map<String, Integer>> triggerImport() {
        return ResponseEntity.ok(externalImportService.importAll());
    }
}
