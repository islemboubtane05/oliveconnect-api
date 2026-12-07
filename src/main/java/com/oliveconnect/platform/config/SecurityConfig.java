
package com.oliveconnect.platform.config;

import com.oliveconnect.platform.repository.UtilisateurRepository;
import com.oliveconnect.platform.security.JwtAuthFilter;

import lombok.RequiredArgsConstructor;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;

import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configuration centrale de la sécurité de l'application OliveConnect.
 *
 * Cette classe configure :
 * - Le chargement des utilisateurs depuis MongoDB.
 * - L'encodage et la vérification des mots de passe.
 * - L'authentification avec Spring Security.
 * - La vérification des tokens JWT.
 * - Les règles générales d'accès aux API.
 *
 * IMPORTANT :
 * Les rôles principaux sont :
 * AGRICULTEUR, RESPONSABLE et ADMINISTRATEUR.
 *
 * Le typeResponsable (RESPONSABLE_COLLECTE, CHEF_EQUIPE,
 * RESPONSABLE_LOGISTIQUE, etc.) est une information distincte.
 * Il ne doit pas être utilisé comme autorité Spring Security.
 */
@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final UtilisateurRepository utilisateurRepository;

    /**
     * Encode les mots de passe avec BCrypt.
     *
     * BCrypt permet de stocker les mots de passe sous forme
     * de hash plutôt qu'en texte brut.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Charge un utilisateur depuis MongoDB à partir de son email.
     *
     * On attribue uniquement le rôle principal de l'utilisateur.
     *
     * Exemples :
     * - AGRICULTEUR    -> ROLE_AGRICULTEUR
     * - RESPONSABLE    -> ROLE_RESPONSABLE
     * - ADMINISTRATEUR -> ROLE_ADMINISTRATEUR
     *
     * Le typeResponsable est vérifié séparément dans les services
     * pour les opérations réservées à un type particulier.
     */
    @Bean
    public UserDetailsService userDetailsService() {

        return username -> utilisateurRepository.findByEmail(username)
                .map(utilisateur ->
                        org.springframework.security.core.userdetails.User.builder()
                                .username(utilisateur.getEmail())
                                .password(utilisateur.getMotDePasseHash())
                                .authorities("ROLE_" + utilisateur.getRole().name())
                                .build()
                )
                .orElseThrow(() ->
                        new UsernameNotFoundException("Utilisateur non trouvé")
                );
    }

    /**
     * Configure le fournisseur d'authentification.
     *
     * Il utilise :
     * - UserDetailsService pour retrouver le compte MongoDB.
     * - BCryptPasswordEncoder pour vérifier le mot de passe.
     */
    @Bean
    public AuthenticationProvider authenticationProvider() {

        DaoAuthenticationProvider authProvider =
                new DaoAuthenticationProvider(userDetailsService());

        authProvider.setPasswordEncoder(passwordEncoder());

        return authProvider;
    }

    /**
     * Expose l'AuthenticationManager utilisé notamment
     * par le service d'authentification.
     */
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config
    ) throws Exception {

        return config.getAuthenticationManager();
    }

    /**
     * Configure la chaîne de filtres de sécurité HTTP.
     *
     * Les règles générales sont définies ici.
     * Les autorisations détaillées de chaque fonctionnalité
     * sont contrôlées dans les contrôleurs avec @PreAuthorize.
     */
    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            JwtAuthFilter jwtAuthFilter
    ) throws Exception {

        http

                // API REST : désactivation de CSRF car
                // l'application utilise une authentification JWT.
                .csrf(AbstractHttpConfigurer::disable)

                // Application sans session HTTP.
                // Chaque requête protégée doit fournir son token JWT.
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                // Définition des règles générales d'accès aux endpoints.
                .authorizeHttpRequests(auth -> auth

                        // Connexion, inscription et autres endpoints
                        // d'authentification accessibles sans token.
                        .requestMatchers(
                                "/api/auth/**",
                                "/api/health"
                        ).permitAll()

                        // Endpoints publics de consultation des vergers
                        // et des informations publiques de la carte.
                        .requestMatchers("/api/public/**").permitAll()

                        // Toutes les opérations d'administration
                        // nécessitent le rôle ADMINISTRATEUR.
                        .requestMatchers("/api/admin/**")
                        .hasRole("ADMINISTRATEUR")

                        /*
                         * Toutes les autres API nécessitent une connexion.
                         *
                         * On ne définit pas ici de rôle pour :
                         * - /api/ressources/**
                         * - /api/tournees/**
                         * - /api/declarations/**
                         * - /api/vergers/**
                         *
                         * Ces fonctionnalités peuvent être utilisées
                         * par différents rôles selon l'opération.
                         *
                         * Les contrôleurs utilisent @PreAuthorize
                         * pour vérifier le rôle principal.
                         *
                         * Les services vérifient le typeResponsable,
                         * les droits de propriété et les règles métier.
                         */
                        .anyRequest().authenticated()
                )

                // Utilisation du fournisseur d'authentification personnalisé.
                .authenticationProvider(authenticationProvider())

                // Vérification du token JWT avant le filtre standard
                // d'authentification par nom d'utilisateur et mot de passe.
                .addFilterBefore(
                        jwtAuthFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}
