package com.oliveconnect.platform.service;

import com.oliveconnect.platform.entity.ProfilResponsableCollecte;
import com.oliveconnect.platform.entity.enums.TypeResponsable;
import com.oliveconnect.platform.security.CurrentUserService;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RessourceServiceTest {

    private final CurrentUserService currentUserService = mock(CurrentUserService.class);

    @Test
    void someTest() {
        // [CHANGEMENT] Utilisation de ProfilResponsableCollecte (sous-classe) au lieu de ProfilResponsable
        when(currentUserService.getResponsableProfile()).thenReturn(
                ProfilResponsableCollecte.builder()
                        .typeResponsable(TypeResponsable.RESPONSABLE_COLLECTE)
                        .zoneAffectee("Sfax Nord")
                        .build());
        // ... (le reste du test)
    }
}