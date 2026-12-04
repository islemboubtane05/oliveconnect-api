package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.request.TourneeRequest;
import com.oliveconnect.platform.dto.response.TourneeResponse;
import com.oliveconnect.platform.entity.DeclarationCollecte;
import com.oliveconnect.platform.entity.ProfilResponsable;
import com.oliveconnect.platform.entity.Ressource;
import com.oliveconnect.platform.entity.Tournee;
import com.oliveconnect.platform.entity.Verger;
import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutDeclaration;
import com.oliveconnect.platform.entity.enums.StatutRessource;
import com.oliveconnect.platform.entity.enums.StatutTournee;
import com.oliveconnect.platform.entity.enums.TypeRessource;
import com.oliveconnect.platform.exception.ConflictException;
import com.oliveconnect.platform.exception.ForbiddenException;
import com.oliveconnect.platform.exception.InvalidStateException;
import com.oliveconnect.platform.model.Utilisateur;
import com.oliveconnect.platform.repository.DeclarationCollecteRepository;
import com.oliveconnect.platform.repository.ProfilResponsableRepository;
import com.oliveconnect.platform.repository.RessourceRepository;
import com.oliveconnect.platform.repository.TourneeRepository;
import com.oliveconnect.platform.repository.UtilisateurRepository;
import com.oliveconnect.platform.repository.VergerRepository;
import com.oliveconnect.platform.security.CurrentUserService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TourneeServiceTest {

    private final TourneeRepository tourneeRepo = mock(TourneeRepository.class);
    private final VergerRepository vergerRepo = mock(VergerRepository.class);
    private final RessourceRepository ressourceRepo = mock(RessourceRepository.class);
    private final DeclarationCollecteRepository declRepo = mock(DeclarationCollecteRepository.class);
    private final UtilisateurRepository userRepo = mock(UtilisateurRepository.class);
    private final ProfilResponsableRepository profilRepo = mock(ProfilResponsableRepository.class);
    private final CurrentUserService currentUser = mock(CurrentUserService.class);
    private final NotificationService notifService = mock(NotificationService.class);

    private final TourneeService service = new TourneeService(
            tourneeRepo, vergerRepo, ressourceRepo, declRepo, userRepo, profilRepo, currentUser, notifService);

    @Test
    void create_resourceAlreadyAssigned_throwsConflict409() {
        setupValidRcAndChef();
        when(ressourceRepo.findById("BENNE_1")).thenReturn(Optional.of(
                Ressource.builder().id("BENNE_1").type(TypeRessource.BENNE).statut(StatutRessource.AFFECTEE).build()));

        TourneeRequest req = baseRequest();
        assertThrows(ConflictException.class, () -> service.create(req));
    }

    @Test
    void create_valid_marksResourcesAffecteeAndDeclarationsPlanifiee() {
        setupValidRcAndChef();
        Ressource benne = Ressource.builder().id("BENNE_1").type(TypeRessource.BENNE).nom("B1").capacite(1000.0).statut(StatutRessource.DISPONIBLE).build();
        Ressource tracteur = Ressource.builder().id("TRACTEUR_1").type(TypeRessource.TRACTEUR).nom("T1").statut(StatutRessource.DISPONIBLE).build();
        when(ressourceRepo.findById("BENNE_1")).thenReturn(Optional.of(benne));
        when(ressourceRepo.findById("TRACTEUR_1")).thenReturn(Optional.of(tracteur));
        when(tourneeRepo.save(any())).thenAnswer(inv -> {
            Tournee t = inv.getArgument(0);
            t.setId("T1");
            return t;
        });

        DeclarationCollecte decl = DeclarationCollecte.builder()
                .id("D1")
                .statutActuel(StatutDeclaration.VALIDEE)
                .historiqueStatuts(new ArrayList<>())
                .build();
        when(declRepo.findById("D1")).thenReturn(Optional.of(decl));

        TourneeRequest req = baseRequest();
        req.setDeclarationIds(List.of("D1"));

        TourneeResponse res = service.create(req);
        assertEquals(StatutTournee.PLANIFIEE, res.getStatut());
        assertEquals(StatutRessource.AFFECTEE, benne.getStatut());
        assertEquals(StatutDeclaration.PLANIFIEE, decl.getStatutActuel());
    }

    @Test
    void finish_enCours_freesResources() {
        when(currentUser.getCurrentUserId()).thenReturn("USR_CE_01");
        Ressource benne = Ressource.builder().id("BENNE_1").statut(StatutRessource.AFFECTEE).build();
        Tournee t = Tournee.builder()
                .id("T1")
                .statut(StatutTournee.EN_COURS)
                .chefEquipeId("USR_CE_01")
                .ressources(List.of(Tournee.RessourceSnapshot.builder().ressourceId("BENNE_1").build()))
                .build();
        when(tourneeRepo.findById("T1")).thenReturn(Optional.of(t));
        when(tourneeRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(ressourceRepo.findAllById(List.of("BENNE_1"))).thenReturn(List.of(benne));

        TourneeResponse res = service.finish("T1");
        assertEquals(StatutTournee.TERMINEE, res.getStatut());
        assertEquals(StatutRessource.DISPONIBLE, benne.getStatut());
    }

    @Test
    void cancel_enCours_throwsInvalidState409() {
        when(tourneeRepo.findById("T1")).thenReturn(Optional.of(
                Tournee.builder().id("T1").statut(StatutTournee.EN_COURS).build()));

        assertThrows(InvalidStateException.class, () -> service.cancel("T1"));
    }

    @Test
    void start_otherChef_throwsForbidden403() {
        when(currentUser.getCurrentUserId()).thenReturn("USR_CE_OTHER");
        when(tourneeRepo.findById("T1")).thenReturn(Optional.of(
                Tournee.builder().id("T1").statut(StatutTournee.PLANIFIEE).chefEquipeId("USR_CE_01").build()));

        assertThrows(ForbiddenException.class, () -> service.start("T1"));
    }

    private void setupValidRcAndChef() {
        when(currentUser.getResponsableProfile()).thenReturn(
                ProfilResponsable.builder().role(Role.RESPONSABLE_COLLECTE).zoneAffectee("Sfax Nord").build());
        when(currentUser.getCurrentUserId()).thenReturn("USR_RC_01");
        when(vergerRepo.findById("V1")).thenReturn(Optional.of(
                Verger.builder().id("V1").nom("El Baraka").zone("Sfax Nord").build()));
        when(userRepo.findById("USR_CE_01")).thenReturn(Optional.of(
                Utilisateur.builder().id("USR_CE_01").nomComplet("Ali").role(Role.CHEF_EQUIPE).build()));
        when(profilRepo.findByUtilisateurId("USR_CE_01")).thenReturn(Optional.of(
                ProfilResponsable.builder().utilisateurId("USR_CE_01").role(Role.CHEF_EQUIPE).tourneeEnCours(null).build()));
    }

    private TourneeRequest baseRequest() {
        TourneeRequest req = new TourneeRequest();
        req.setDateDebut(Instant.now());
        req.setVergerId("V1");
        req.setChefEquipeId("USR_CE_01");
        req.setRessourceIds(List.of("BENNE_1", "TRACTEUR_1"));
        return req;
    }
}
