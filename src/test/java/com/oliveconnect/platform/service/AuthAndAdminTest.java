package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.LoginRequest;
import com.oliveconnect.platform.dto.RegisterRequest;
import com.oliveconnect.platform.entity.ProfilAgriculteur;
import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutCompte;
import com.oliveconnect.platform.exception.ForbiddenException;
import com.oliveconnect.platform.model.Utilisateur;
import com.oliveconnect.platform.repository.ProfilAgriculteurRepository;
import com.oliveconnect.platform.repository.UtilisateurRepository;
import com.oliveconnect.platform.security.JwtService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class AuthAndAdminTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private UtilisateurRepository utilisateurRepository;

    @MockitoBean
    private ProfilAgriculteurRepository profilAgriculteurRepository;

    @Test
    void register_bodyRequestsAdmin_forcesAgriculteurAndEnAttente() {
        when(utilisateurRepository.findByEmail("new@olive.tn")).thenReturn(Optional.empty());
        when(utilisateurRepository.save(any())).thenAnswer(inv -> {
            Utilisateur u = inv.getArgument(0);
            u.setId("USR_NEW");
            return u;
        });

        RegisterRequest req = new RegisterRequest();
        req.setNomComplet("Sami");
        req.setEmail("new@olive.tn");
        req.setMotDePasse("Password123!");
        req.setRole("ADMINISTRATEUR");

        authService.register(req);

        ArgumentCaptor<Utilisateur> userCaptor = ArgumentCaptor.forClass(Utilisateur.class);
        verify(utilisateurRepository).save(userCaptor.capture());
        assertEquals(Role.AGRICULTEUR, userCaptor.getValue().getRole());
        assertEquals(StatutCompte.EN_ATTENTE, userCaptor.getValue().getStatutCompte());

        ArgumentCaptor<ProfilAgriculteur> profilCaptor = ArgumentCaptor.forClass(ProfilAgriculteur.class);
        verify(profilAgriculteurRepository).save(profilCaptor.capture());
        assertEquals("USR_NEW", profilCaptor.getValue().getUtilisateurId());
    }

    @Test
    void login_accountEnAttente_throwsForbidden403() {
        Utilisateur pending = Utilisateur.builder()
                .id("USR_P")
                .email("pending@olive.tn")
                .motDePasseHash(passwordEncoder.encode("Password123!"))
                .role(Role.AGRICULTEUR)
                .statutCompte(StatutCompte.EN_ATTENTE)
                .build();
        when(utilisateurRepository.findByEmail("pending@olive.tn")).thenReturn(Optional.of(pending));

        LoginRequest req = new LoginRequest();
        req.setEmail("pending@olive.tn");
        req.setMotDePasse("Password123!");

        assertThrows(ForbiddenException.class, () -> authService.login(req));
    }

    @Test
    void adminActivateUser_andNonAdminForbidden() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        Utilisateur admin = Utilisateur.builder()
                .id("USR_ADMIN")
                .email("admin@olive.tn")
                .motDePasseHash("hash")
                .role(Role.ADMINISTRATEUR)
                .statutCompte(StatutCompte.ACTIF)
                .build();
        Utilisateur agri = Utilisateur.builder()
                .id("USR_AGRI")
                .email("agri@olive.tn")
                .motDePasseHash("hash")
                .nomComplet("Ali")
                .role(Role.AGRICULTEUR)
                .statutCompte(StatutCompte.EN_ATTENTE)
                .build();

        when(utilisateurRepository.findByEmail("admin@olive.tn")).thenReturn(Optional.of(admin));
        when(utilisateurRepository.findByEmail("agri@olive.tn")).thenReturn(Optional.of(agri));
        when(utilisateurRepository.findById("USR_AGRI")).thenReturn(Optional.of(agri));
        when(utilisateurRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        String adminToken = jwtService.generateToken(
                new User("admin@olive.tn", "hash", Collections.singleton(() -> "ROLE_ADMINISTRATEUR")));
        String agriToken = jwtService.generateToken(
                new User("agri@olive.tn", "hash", Collections.singleton(() -> "ROLE_AGRICULTEUR")));

        mockMvc.perform(patch("/api/admin/utilisateurs/USR_AGRI/statut")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"statutCompte\":\"ACTIF\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statutCompte").value("ACTIF"));

        mockMvc.perform(get("/api/admin/utilisateurs")
                        .header("Authorization", "Bearer " + agriToken))
                .andExpect(status().isForbidden());
    }
}
