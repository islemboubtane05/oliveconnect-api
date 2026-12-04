package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.AuthResponse;
import com.oliveconnect.platform.dto.LoginRequest;
import com.oliveconnect.platform.dto.RegisterRequest;
import com.oliveconnect.platform.exception.ConflictException;
import com.oliveconnect.platform.model.Utilisateur;
import com.oliveconnect.platform.repository.UtilisateurRepository;
import com.oliveconnect.platform.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    // INSCRIPTION
    public String register(RegisterRequest request) {
        if (utilisateurRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new ConflictException("Cet email est déjà utilisé.");
        }

        Utilisateur utilisateur = Utilisateur.builder()
                .nomComplet(request.getNomComplet())
                .email(request.getEmail())
                .motDePasse(passwordEncoder.encode(request.getMotDePasse()))
                .role(request.getRole())
                .build();

        utilisateurRepository.save(utilisateur);
        return "Utilisateur enregistré avec succès !";
    }

    // CONNEXION
    public AuthResponse login(LoginRequest request) {
        // 1. Vérifier l'email et le mot de passe via Spring Security
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getMotDePasse())
        );

        // 2. Si on arrive ici, l'authentification est réussie. On récupère l'utilisateur.
        Utilisateur utilisateur = utilisateurRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur non trouvé"));

        // 3. On crée un UserDetails (utilisé par Spring Security)
        UserDetails userDetails = new User(
                utilisateur.getEmail(),
                utilisateur.getMotDePasse(),
                Collections.singleton(() -> utilisateur.getRole())
        );

        // 4. On génère le Token JWT
        String jwtToken = jwtService.generateToken(userDetails);

        // 5. On renvoie la réponse
        return AuthResponse.builder()
                .token(jwtToken)
                .role(utilisateur.getRole())
                .nomComplet(utilisateur.getNomComplet())
                .build();
    }
}