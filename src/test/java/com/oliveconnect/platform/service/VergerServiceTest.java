package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.response.PublicVergerResponse;
import com.oliveconnect.platform.dto.response.VergerResponse;
import com.oliveconnect.platform.entity.DeclarationCollecte;
import com.oliveconnect.platform.entity.Verger;
import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutDeclaration;
import com.oliveconnect.platform.entity.enums.StatutRecolte;
import com.oliveconnect.platform.exception.ConflictException;
import com.oliveconnect.platform.exception.ForbiddenException;
import com.oliveconnect.platform.model.Utilisateur;
import com.oliveconnect.platform.repository.DeclarationCollecteRepository;
import com.oliveconnect.platform.repository.VergerRepository;
import com.oliveconnect.platform.security.CurrentUserService;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.query.Query;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VergerServiceTest {

    private final VergerRepository vergerRepository = mock(VergerRepository.class);
    private final DeclarationCollecteRepository declarationRepo = mock(DeclarationCollecteRepository.class);
    private final CurrentUserService currentUserService = mock(CurrentUserService.class);
    private final MongoTemplate mongoTemplate = mock(MongoTemplate.class);
    private final NotificationService notificationService = mock(NotificationService.class);
    private final VergerService vergerService =
            new VergerService(vergerRepository, declarationRepo, currentUserService, mongoTemplate, notificationService);

    @Test
    void listAuthorized_farmer_returnsOnlyOwnVergers() {
        Utilisateur agri = Utilisateur.builder().id("U1").role(Role.AGRICULTEUR).build();
        when(currentUserService.getCurrentUtilisateur()).thenReturn(agri);
        when(currentUserService.getAgriculteurId()).thenReturn("AGRI_001");
        when(vergerRepository.findByAgriculteurId("AGRI_001")).thenReturn(List.of(
                Verger.builder().id("V1").nom("El Baraka").zone("Sfax Nord").agriculteurId("AGRI_001").build()
        ));

        List<VergerResponse> result = vergerService.listAuthorized();
        assertEquals(1, result.size());
        assertEquals("V1", result.get(0).getId());
    }

    @Test
    void getById_otherFarmer_throwsForbidden403() {
        Utilisateur other = Utilisateur.builder().id("U2").role(Role.AGRICULTEUR).build();
        when(currentUserService.getCurrentUtilisateur()).thenReturn(other);
        when(currentUserService.getAgriculteurId()).thenReturn("AGRI_002");
        when(vergerRepository.findById("V1")).thenReturn(Optional.of(
                Verger.builder().id("V1").agriculteurId("AGRI_001").build()
        ));

        assertThrows(ForbiddenException.class, () -> vergerService.getById("V1"));
    }

    @Test
    void delete_openDeclarationExists_throwsConflict409() {
        when(currentUserService.getAgriculteurId()).thenReturn("AGRI_001");
        when(vergerRepository.findById("V1")).thenReturn(Optional.of(
                Verger.builder().id("V1").agriculteurId("AGRI_001").build()
        ));
        when(declarationRepo.findByVergerIdAndStatutActuelIn(eq("V1"), any()))
                .thenReturn(List.of(DeclarationCollecte.builder().id("D1").statutActuel(StatutDeclaration.VALIDEE).build()));

        assertThrows(ConflictException.class, () -> vergerService.delete("V1"));
    }

    @Test
    void listPublic_mapsLightDtoWithoutPrivateFields() {
        when(mongoTemplate.find(any(Query.class), eq(Verger.class))).thenReturn(List.of(
                Verger.builder()
                        .id("V1")
                        .nom("El Baraka")
                        .zone("Sfax Nord")
                        .variete("Chemlali")
                        .localisation(new GeoJsonPoint(10.7601, 34.7405))
                        .agriculteurId("AGRI_001")
                        .statutRecolte(StatutRecolte.PRET_A_RECOLTER)
                        .build()
        ));

        List<PublicVergerResponse> res = vergerService.listPublic(null, null, null, null);
        assertEquals(1, res.size());
        assertEquals(10.7601, res.get(0).getLongitude());
        assertEquals(34.7405, res.get(0).getLatitude());
    }
}
