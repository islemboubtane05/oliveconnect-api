
package com.oliveconnect.platform.service;

import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutCompte;
import com.oliveconnect.platform.model.Utilisateur;
import com.oliveconnect.platform.repository.RessourceRepository;
import com.oliveconnect.platform.repository.UtilisateurRepository;
import com.oliveconnect.platform.repository.VergerRepository;
import com.oliveconnect.platform.security.JwtService;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import tools.jackson.databind.ObjectMapper;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class ExternalImportServiceTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JwtService jwtService;

    // Simulation du repository utilisateur pour contrôler les données
    // retournées pendant les tests de sécurité.
    @MockitoBean
    private UtilisateurRepository utilisateurRepository;

    /**
     * Vérifie que :
     * - Un verger valide est importé.
     * - Un verger invalide est ignoré.
     * - Le repository sauvegarde uniquement le verger valide.
     */
    @Test
    void applyReferentiels_validImportedInvalidSkipped() {

        // Création des dépendances simulées.
        VergerRepository vergerRepo = mock(VergerRepository.class);
        RessourceRepository resRepo = mock(RessourceRepository.class);

        // MongoTemplate remplace ici l'ancien ProfilResponsableRepository.
        // Il est nécessaire pour correspondre au constructeur actualisé
        // d'ExternalImportService.
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);

        // Validateur réel pour vérifier les annotations Jakarta Validation.
        Validator validator =
                Validation.buildDefaultValidatorFactory().getValidator();

        // Création du service avec ses nouvelles dépendances.
        ExternalImportService service = new ExternalImportService(
                vergerRepo,
                resRepo,
                mongoTemplate,
                validator,
                new ObjectMapper()
        );

        // Création d'un verger valide.
        ExternalImportService.VergerImportItem valid =
                new ExternalImportService.VergerImportItem();

        valid.setId("V_OK");
        valid.setNom("Verger OK");
        valid.setZone("Sfax Nord");
        valid.setVariete("Chemlali");
        valid.setLongitude(10.76);
        valid.setLatitude(34.74);
        valid.setAgriculteurId("AGRI_001");

        // Création d'un verger invalide :
        // son nom est vide alors que le champ porte @NotBlank.
        ExternalImportService.VergerImportItem invalid =
                new ExternalImportService.VergerImportItem();

        invalid.setNom("");

        // Préparation du payload contenant les deux vergers.
        ExternalImportService.ReferentielsPayload payload =
                new ExternalImportService.ReferentielsPayload();

        payload.setVergers(List.of(valid, invalid));

        // Exécution de l'import.
        int count = service.applyReferentiels(payload);

        // Un seul élément doit être importé.
        assertEquals(1, count);

        // Le repository doit sauvegarder un seul verger.
        verify(vergerRepo, times(1)).save(any());
    }

    /**
     * Vérifie qu'un utilisateur AGRICULTEUR ne peut pas déclencher
     * l'import réservé à l'administrateur.
     *
     * Le résultat HTTP attendu est 403 Forbidden.
     */
    @Test
    void triggerImport_nonAdmin_returns403() throws Exception {

        // Préparation de MockMvc avec les filtres de sécurité Spring.
        MockMvc mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        // Création d'un utilisateur agriculteur actif.
        Utilisateur agri = Utilisateur.builder()
                .id("USR_1")
                .email("agri@olive.tn")
                .motDePasseHash("hash")
                .role(Role.AGRICULTEUR)
                .statutCompte(StatutCompte.ACTIF)
                .build();

        // Simulation de la recherche de l'utilisateur par email.
        when(utilisateurRepository.findByEmail("agri@olive.tn"))
                .thenReturn(Optional.of(agri));

        // Génération d'un JWT contenant le rôle AGRICULTEUR.
        String token = jwtService.generateToken(
                new User(
                        "agri@olive.tn",
                        "hash",
                        Collections.singleton(() -> "ROLE_AGRICULTEUR")
                )
        );

        // Tentative d'accès à l'endpoint réservé à l'administrateur.
        // L'accès doit être refusé avec le statut HTTP 403.
        mockMvc.perform(
                        post("/api/admin/import")
                                .header("Authorization", "Bearer " + token)
                )
                .andExpect(status().isForbidden());
    }
}
