package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.request.RessourceRequest;
import com.oliveconnect.platform.entity.Ressource;
import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutCompte;
import com.oliveconnect.platform.entity.enums.StatutRessource;
import com.oliveconnect.platform.entity.enums.TypeRessource;
import com.oliveconnect.platform.exception.ConflictException;
import com.oliveconnect.platform.model.Utilisateur;
import com.oliveconnect.platform.repository.RessourceRepository;
import com.oliveconnect.platform.repository.TourneeRepository;
import com.oliveconnect.platform.repository.UtilisateurRepository;
import com.oliveconnect.platform.security.CurrentUserService;
import com.oliveconnect.platform.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class RessourceServiceTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UtilisateurRepository utilisateurRepository;

    @Test
    void create_benneWithoutCapacite_throwsIllegalArgument400() {
        RessourceRepository repo = mock(RessourceRepository.class);
        TourneeRepository tourneeRepo = mock(TourneeRepository.class);
        CurrentUserService currentUser = mock(CurrentUserService.class);
        RessourceService service = new RessourceService(repo, tourneeRepo, currentUser);

        RessourceRequest req = new RessourceRequest();
        req.setType(TypeRessource.BENNE);
        req.setNom("Benne X");
        req.setCapacite(null);

        assertThrows(IllegalArgumentException.class, () -> service.create(req));
    }

    @Test
    void delete_affectee_throwsConflict409() {
        RessourceRepository repo = mock(RessourceRepository.class);
        TourneeRepository tourneeRepo = mock(TourneeRepository.class);
        CurrentUserService currentUser = mock(CurrentUserService.class);
        RessourceService service = new RessourceService(repo, tourneeRepo, currentUser);

        when(repo.findById("BENNE_1")).thenReturn(Optional.of(
                Ressource.builder().id("BENNE_1").statut(StatutRessource.AFFECTEE).build()));

        assertThrows(ConflictException.class, () -> service.delete("BENNE_1"));
    }

    @Test
    void createEndpoint_nonLogistics_returns403() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        Utilisateur rc = Utilisateur.builder()
                .id("USR_RC")
                .email("rc@olive.tn")
                .motDePasseHash("hash")
                .role(Role.RESPONSABLE_COLLECTE)
                .statutCompte(StatutCompte.ACTIF)
                .build();
        when(utilisateurRepository.findByEmail("rc@olive.tn")).thenReturn(Optional.of(rc));

        String token = jwtService.generateToken(
                new User("rc@olive.tn", "hash", Collections.singleton(() -> "ROLE_RESPONSABLE_COLLECTE")));

        mockMvc.perform(post("/api/ressources")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"TRACTEUR\",\"nom\":\"Tracteur 2\"}"))
                .andExpect(status().isForbidden());
    }
}
