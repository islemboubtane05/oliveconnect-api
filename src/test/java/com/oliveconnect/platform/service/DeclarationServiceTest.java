
package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.request.DeclarationRequest;
import com.oliveconnect.platform.dto.request.UpdateDeclarationRequest;
import com.oliveconnect.platform.dto.response.DeclarationResponse;
import com.oliveconnect.platform.entity.DeclarationCollecte;
import com.oliveconnect.platform.entity.ProfilAgriculteur;
import com.oliveconnect.platform.entity.ProfilResponsableCollecte;
import com.oliveconnect.platform.entity.Tournee;
import com.oliveconnect.platform.entity.Verger;
import com.oliveconnect.platform.entity.enums.StatutDeclaration;
import com.oliveconnect.platform.entity.enums.StatutTournee;
import com.oliveconnect.platform.entity.enums.TypeDeclaration;
import com.oliveconnect.platform.entity.enums.TypeResponsable;
import com.oliveconnect.platform.exception.ForbiddenException;
import com.oliveconnect.platform.exception.InvalidStateException;
import com.oliveconnect.platform.repository.DeclarationCollecteRepository;
import com.oliveconnect.platform.repository.ProfilAgriculteurRepository;
import com.oliveconnect.platform.repository.ProfilResponsableRepository;
import com.oliveconnect.platform.repository.TourneeRepository;
import com.oliveconnect.platform.repository.VergerRepository;
import com.oliveconnect.platform.security.CurrentUserService;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DeclarationServiceTest {

    // Repositories utilisés par DeclarationService.
    private final DeclarationCollecteRepository declarationRepo =
            mock(DeclarationCollecteRepository.class);

    private final VergerRepository vergerRepo =
            mock(VergerRepository.class);

    private final ProfilAgriculteurRepository profilRepo =
            mock(ProfilAgriculteurRepository.class);

    private final ProfilResponsableRepository profilResponsableRepo =
            mock(ProfilResponsableRepository.class);

    private final TourneeRepository tourneeRepo =
            mock(TourneeRepository.class);

    // Dépendance existante : on utilise un mock pour les tests.
    private final CurrentUserService currentUserService =
            mock(CurrentUserService.class);

    private final NotificationService notificationService =
            mock(NotificationService.class);

    // Les 7 dépendances doivent respecter l'ordre du constructeur.
    private final DeclarationService service = new DeclarationService(
            declarationRepo,
            vergerRepo,
            profilRepo,
            profilResponsableRepo,
            tourneeRepo,
            currentUserService,
            notificationService
    );

    /*
     * Prépare un utilisateur responsable de collecte.
     * Le service récupère maintenant son profil concret
     * depuis ProfilResponsableRepository.
     */
    private void givenResponsableCollecte() {

        ProfilResponsableCollecte profil =
                ProfilResponsableCollecte.builder()
                        .typeResponsable(TypeResponsable.RESPONSABLE_COLLECTE)
                        .zoneAffectee("Sfax Nord")
                        .build();

        when(currentUserService.getCurrentUserId())
                .thenReturn("U_RC");

        when(profilResponsableRepo.findByUtilisateurIdAndTypeResponsable(
                "U_RC",
                TypeResponsable.RESPONSABLE_COLLECTE
        )).thenReturn(Optional.of(profil));
    }

    @Test
    void validate_soumise_transitionsToValideeAndAppendsHistory() {

        givenResponsableCollecte();

        DeclarationCollecte d = DeclarationCollecte.builder()
                .id("D1")
                .verger(
                        DeclarationCollecte.VergerSnapshot.builder()
                                .id("V1")
                                .nom("El Baraka")
                                .zone("Sfax Nord")
                                .build()
                )
                .agriculteur(
                        DeclarationCollecte.AgriculteurSnapshot.builder()
                                .id("AGRI_001")
                                .numero("2026001")
                                .build()
                )
                .statutActuel(StatutDeclaration.SOUMISE)
                .historiqueStatuts(new ArrayList<>())
                .build();

        when(declarationRepo.findById("D1"))
                .thenReturn(Optional.of(d));

        when(declarationRepo.save(any()))
                .thenAnswer(inv -> inv.getArgument(0));

        DeclarationResponse res = service.validate("D1");

        assertEquals(StatutDeclaration.VALIDEE, res.getStatutActuel());
        assertEquals(1, res.getHistoriqueStatuts().size());
    }

    @Test
    void validate_alreadyRejected_throwsInvalidState409() {

        givenResponsableCollecte();

        DeclarationCollecte d = DeclarationCollecte.builder()
                .id("D1")
                .verger(
                        DeclarationCollecte.VergerSnapshot.builder()
                                .id("V1")
                                .zone("Sfax Nord")
                                .build()
                )
                .statutActuel(StatutDeclaration.REJETEE)
                .build();

        when(declarationRepo.findById("D1"))
                .thenReturn(Optional.of(d));

        assertThrows(
                InvalidStateException.class,
                () -> service.validate("D1")
        );
    }

    @Test
    void create_otherFarmersVerger_throwsForbidden403() {

        when(currentUserService.getCurrentUserId())
                .thenReturn("U2");

        when(profilRepo.findByUtilisateurId("U2"))
                .thenReturn(Optional.of(
                        ProfilAgriculteur.builder()
                                .id("AGRI_002")
                                .utilisateurId("U2")
                                .build()
                ));

        when(vergerRepo.findById("V1"))
                .thenReturn(Optional.of(
                        Verger.builder()
                                .id("V1")
                                .agriculteurId("AGRI_001")
                                .build()
                ));

        DeclarationRequest req = new DeclarationRequest();
        req.setVergerId("V1");
        req.setType(TypeDeclaration.PLANIFIEE);
        req.setQuantiteEstimee(500.0);

        assertThrows(
                ForbiddenException.class,
                () -> service.create(req)
        );
    }

    @Test
    void update_linkedTourneeEnCours_throwsInvalidState409() {

        when(currentUserService.getAgriculteurId())
                .thenReturn("AGRI_001");

        DeclarationCollecte d = DeclarationCollecte.builder()
                .id("D1")
                .agriculteur(
                        DeclarationCollecte.AgriculteurSnapshot.builder()
                                .id("AGRI_001")
                                .build()
                )
                .statutActuel(StatutDeclaration.PLANIFIEE)
                .tourneeId("T1")
                .build();

        when(declarationRepo.findById("D1"))
                .thenReturn(Optional.of(d));

        when(tourneeRepo.findById("T1"))
                .thenReturn(Optional.of(
                        Tournee.builder()
                                .id("T1")
                                .statut(StatutTournee.EN_COURS)
                                .build()
                ));

        UpdateDeclarationRequest req = new UpdateDeclarationRequest();
        req.setType(TypeDeclaration.URGENTE);
        req.setQuantiteEstimee(900.0);

        assertThrows(
                InvalidStateException.class,
                () -> service.update("D1", req)
        );
    }

    @Test
    void listForResponsable_sortsUrgenteFirst() {

        givenResponsableCollecte();

        DeclarationCollecte planned = DeclarationCollecte.builder()
                .id("D_PLAN")
                .type(TypeDeclaration.PLANIFIEE)
                .historiqueStatuts(List.of(
                        DeclarationCollecte.HistoriqueStatut.builder()
                                .statut(StatutDeclaration.SOUMISE)
                                .date(Instant.parse("2023-11-26T08:00:00Z"))
                                .build()
                ))
                .build();

        DeclarationCollecte urgent = DeclarationCollecte.builder()
                .id("D_URG")
                .type(TypeDeclaration.URGENTE)
                .historiqueStatuts(List.of(
                        DeclarationCollecte.HistoriqueStatut.builder()
                                .statut(StatutDeclaration.SOUMISE)
                                .date(Instant.parse("2023-11-27T08:00:00Z"))
                                .build()
                ))
                .build();

        when(declarationRepo.findByVergerZone("Sfax Nord"))
                .thenReturn(List.of(planned, urgent));

        Page<DeclarationResponse> page =
                service.listForResponsable(null, null, 0, 20);

        assertEquals(2, page.getTotalElements());
        assertEquals("D_URG", page.getContent().get(0).getId());
    }
}
