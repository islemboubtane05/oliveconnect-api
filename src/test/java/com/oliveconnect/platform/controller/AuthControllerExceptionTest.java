package com.oliveconnect.platform.controller;

import com.oliveconnect.platform.exception.ConflictException;
import com.oliveconnect.platform.exception.GlobalExceptionHandler;
import com.oliveconnect.platform.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthControllerExceptionTest {

    private final AuthService authService = mock(AuthService.class);
    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new AuthController(authService))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void register_duplicateEmail_returns409Conflict() throws Exception {
        when(authService.register(any())).thenThrow(new ConflictException("Cet email est déjà utilisé."));

        String body = """
                {
                  "nomComplet": "Ali Ben Salah",
                  "email": "ali@olive.tn",
                  "motDePasse": "Password123!",
                  "role": "ROLE_AGRICULTEUR"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("CONFLICT"))
                .andExpect(jsonPath("$.message").value("Cet email est déjà utilisé."))
                .andExpect(jsonPath("$.path").value("/api/auth/register"));
    }

    @Test
    void register_invalidPayload_returns400WithFieldErrors() throws Exception {
        String body = """
                {
                  "nomComplet": "",
                  "email": "not-an-email",
                  "motDePasse": "",
                  "role": ""
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.nomComplet").exists());
    }
}
