package com.oliveconnect.platform.entity.enums;

// Rôle global simplifié (3 valeurs) pour faciliter les règles @PreAuthorize de Spring Security sans complexifier le Token JWT
public enum Role {
    AGRICULTEUR,
    RESPONSABLE,
    ADMINISTRATEUR
}
