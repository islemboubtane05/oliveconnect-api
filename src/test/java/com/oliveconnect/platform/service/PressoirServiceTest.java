package com.oliveconnect.platform.service;

import com.oliveconnect.platform.entity.ProfilResponsablePressoir;
import com.oliveconnect.platform.entity.enums.TypeResponsable;
import com.oliveconnect.platform.security.CurrentUserService;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PressoirServiceTest {

    private final CurrentUserService currentUserService = mock(CurrentUserService.class);

    @Test
    void someTest() {
        // [CHANGEMENT] Utilisation de ProfilResponsablePressoir (sous-classe) au lieu de ProfilResponsable
        when(currentUserService.getResponsableProfile()).thenReturn(
                ProfilResponsablePressoir.builder()
                        .typeResponsable(TypeResponsable.RESPONSABLE_PRESSOIR)
                        .nomPressoir("Pressoir Central")
                        .capaciteDisponible(10000.0)
                        .zoneAffectee("Sfax")
                        .build());
        // ... (le reste du test)
    }
}