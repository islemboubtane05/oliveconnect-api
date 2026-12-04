package com.oliveconnect.platform.service;

import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutCompte;
import com.oliveconnect.platform.model.Utilisateur;
import com.oliveconnect.platform.repository.ProfilResponsableRepository;
import com.oliveconnect.platform.repository.RessourceRepository;
import com.oliveconnect.platform.repository.UtilisateurRepository;
import com.oliveconnect.platform.repository.VergerRepository;
import com.oliveconnect.platform.security.JwtService;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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

    @MockitoBean
    private UtilisateurRepository utilisateurRepository;

    @Test
    void applyReferentiels_validImportedInvalidSkipped() {
        VergerRepository vergerRepo = mock(VergerRepository.class);
        RessourceRepository resRepo = mock(RessourceRepository.class);
        ProfilResponsableRepository profRepo = mock(ProfilResponsableRepository.class);
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        ExternalImportService service = new ExternalImportService(
                vergerRepo, resRepo, profRepo, validator, new ObjectMapper());

        ExternalImportService.VergerImportItem valid = new ExternalImportService.VergerImportItem();
        valid.setId("V_OK");
        valid.setNom("Verger OK");
        valid.setZone("Sfax Nord");
        valid.setVariete("Chemlali");
        valid.setLongitude(10.76);
        valid.setLatitude(34.74);
        valid.setAgriculteurId("AGRI_001");

        ExternalImportService.VergerImportItem invalid = new ExternalImportService.VergerImportItem();
        invalid.setNom(""); // invalid blank name

        ExternalImportService.ReferentielsPayload payload = new ExternalImportService.ReferentielsPayload();
        payload.setVergers(List.of(valid, invalid));

        int count = service.applyReferentiels(payload);
        assertEquals(1, count);
        verify(vergerRepo, times(1)).save(any());
    }

    @Test
    void triggerImport_nonAdmin_returns403() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        Utilisateur agri = Utilisateur.builder()
                .id("USR_1")
                .email("agri@olive.tn")
                .motDePasseHash("hash")
                .role(Role.AGRICULTEUR)
                .statutCompte(StatutCompte.ACTIF)
                .build();
        when(utilisateurRepository.findByEmail("agri@olive.tn")).thenReturn(Optional.of(agri));

        String token = jwtService.generateToken(
                new User("agri@olive.tn", "hash", Collections.singleton(() -> "ROLE_AGRICULTEUR")));

        mockMvc.perform(post("/api/admin/import")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
