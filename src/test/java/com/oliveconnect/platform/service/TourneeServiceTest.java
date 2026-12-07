package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.request.TourneeRequest;
import com.oliveconnect.platform.dto.response.TourneeResponse;
import com.oliveconnect.platform.entity.*;
import com.oliveconnect.platform.entity.enums.*;
import com.oliveconnect.platform.exception.ConflictException;
import com.oliveconnect.platform.model.Utilisateur; // <-- L'import qui manquait
import com.oliveconnect.platform.repository.*;
import com.oliveconnect.platform.security.CurrentUserService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TourneeServiceTest {

    private final TourneeRepository tourneeRepo = mock(TourneeRepository.class);
    private final VergerRepository vergerRepo = mock(VergerRepository.class);
    private final RessourceRepository ressourceRepo = mock(RessourceRepository.class);
    private final DeclarationCollecteRepository declarationRepo = mock(DeclarationCollecteRepository.class);
    private final UtilisateurRepository utilisateurRepo = mock(UtilisateurRepository.class);
    private final ProfilResponsableRepository profilResponsableRepo = mock(ProfilResponsableRepository.class);
    private final CurrentUserService currentUserService = mock(CurrentUserService.class);
    private final NotificationService notificationService = mock(NotificationService.class);

    private final TourneeService service = new TourneeService(
            tourneeRepo, vergerRepo, ressourceRepo, declarationRepo,
            utilisateurRepo, profilResponsableRepo, currentUserService, notificationService);

    @Test
    void create_withoutBenneOrTracteur_throwsIllegalArgument() {
        // Préparation des données
        Utilisateur chefUser = Utilisateur.builder()
                .id("USR_CE_01")
                .nomComplet("Ali Chef")
                .role(Role.RESPONSABLE)
                .build();
        when(utilisateurRepo.findById("USR_CE_01")).thenReturn(Optional.of(chefUser));

        // [CHANGEMENT] Utilisation de ProfilChefEquipe (sous-classe) au lieu de ProfilResponsable
        ProfilChefEquipe chefProfil = ProfilChefEquipe.builder()
                .utilisateurId("USR_CE_01")
                .typeResponsable(TypeResponsable.CHEF_EQUIPE)
                .zoneAffectee("Sfax Nord")
                .build();
        when(profilResponsableRepo.findByUtilisateurId("USR_CE_01")).thenReturn(Optional.of(chefProfil));

        when(currentUserService.getResponsableProfile()).thenReturn(
                ProfilResponsableCollecte.builder()
                        .typeResponsable(TypeResponsable.RESPONSABLE_COLLECTE)
                        .zoneAffectee("Sfax Nord")
                        .build());
        when(currentUserService.getCurrentUserId()).thenReturn("USR_RC_01");

        when(vergerRepo.findById("V1")).thenReturn(Optional.of(
                Verger.builder().id("V1").zone("Sfax Nord").build()));

        // Action & Assertion
        TourneeRequest req = new TourneeRequest();
        req.setVergerId("V1");
        req.setChefEquipeId("USR_CE_01");
        req.setRessourceIds(List.of("BENNE_1")); // Manque le tracteur

        when(ressourceRepo.findById("BENNE_1")).thenReturn(Optional.of(
                Ressource.builder().id("BENNE_1").type(TypeRessource.BENNE).statut(StatutRessource.DISPONIBLE).build()));

        assertThrows(IllegalArgumentException.class, () -> service.create(req));
    }
}