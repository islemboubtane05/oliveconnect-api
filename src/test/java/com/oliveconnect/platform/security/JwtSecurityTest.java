package com.oliveconnect.platform.security;

import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutCompte;
import com.oliveconnect.platform.model.Utilisateur;
import com.oliveconnect.platform.repository.AdministrateurRepository;
import com.oliveconnect.platform.repository.ProfilAgriculteurRepository;
import com.oliveconnect.platform.repository.ProfilResponsableRepository;
import com.oliveconnect.platform.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;

import java.util.Collections;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(JwtSecurityTest.TestAdminEndpoint.class)
class JwtSecurityTest {

    @RestController
    static class TestAdminEndpoint {
        @GetMapping("/api/test-admin-only")
        @PreAuthorize("hasRole('ADMINISTRATEUR')")
        public String adminOnly() {
            return "ok";
        }
    }

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UtilisateurRepository utilisateurRepository;

    @MockitoBean
    private ProfilAgriculteurRepository profilAgriculteurRepository;

    @MockitoBean
    private ProfilResponsableRepository profilResponsableRepository;

    @MockitoBean
    private AdministrateurRepository administrateurRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void usersMe_noToken_returns401Json() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));
    }

    @Test
    void usersMe_invalidToken_returns401Json() throws Exception {
        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void usersMe_validToken_returns200() throws Exception {
        Utilisateur user = Utilisateur.builder()
                .id("USR_1")
                .email("agri@olive.tn")
                .motDePasseHash("hash")
                .nomComplet("Ali")
                .role(Role.AGRICULTEUR)
                .statutCompte(StatutCompte.ACTIF)
                .build();
        when(utilisateurRepository.findByEmail("agri@olive.tn")).thenReturn(Optional.of(user));
        when(profilAgriculteurRepository.findByUtilisateurId("USR_1")).thenReturn(Optional.empty());

        UserDetails details = new User("agri@olive.tn", "hash", Collections.singleton(() -> "ROLE_AGRICULTEUR"));
        String token = jwtService.generateToken(details);

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("agri@olive.tn"))
                .andExpect(jsonPath("$.role").value("AGRICULTEUR"));
    }

    @Test
    void adminEndpoint_wrongRole_returns403Json() throws Exception {
        Utilisateur user = Utilisateur.builder()
                .id("USR_1")
                .email("agri@olive.tn")
                .motDePasseHash("hash")
                .nomComplet("Ali")
                .role(Role.AGRICULTEUR)
                .statutCompte(StatutCompte.ACTIF)
                .build();
        when(utilisateurRepository.findByEmail("agri@olive.tn")).thenReturn(Optional.of(user));

        UserDetails details = new User("agri@olive.tn", "hash", Collections.singleton(() -> "ROLE_AGRICULTEUR"));
        String token = jwtService.generateToken(details);

        mockMvc.perform(get("/api/test-admin-only")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));
    }
}
