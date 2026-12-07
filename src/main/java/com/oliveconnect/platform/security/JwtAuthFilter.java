
package com.oliveconnect.platform.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.lang.NonNull;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    /**
     * Vérifie le JWT présent dans l'en-tête Authorization.
     *
     * Format attendu :
     * Authorization: Bearer <token>
     */
    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");

        // Sans token Bearer, on laisse Spring Security appliquer
        // les règles d'accès configurées pour la route.
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        final String jwt = authHeader.substring(7);

        try {

            // Extraction de l'email contenu dans le sujet du JWT.
            final String userEmail = jwtService.extractUsername(jwt);

            // Évite de remplacer une authentification déjà établie.
            if (userEmail != null
                    && SecurityContextHolder.getContext().getAuthentication() == null) {

                // Recharge le compte depuis MongoDB.
                UserDetails userDetails =
                        userDetailsService.loadUserByUsername(userEmail);

                // Vérifie la signature, l'utilisateur et l'expiration.
                if (jwtService.isTokenValid(jwt, userDetails)) {

                    /*
                     * Les autorités proviennent du UserDetails chargé
                     * depuis MongoDB.
                     *
                     * Exemple :
                     * AGRICULTEUR   -> ROLE_AGRICULTEUR
                     * RESPONSABLE   -> ROLE_RESPONSABLE
                     * ADMINISTRATEUR -> ROLE_ADMINISTRATEUR
                     */
                    UsernamePasswordAuthenticationToken authToken =
                            new UsernamePasswordAuthenticationToken(
                                    userDetails,
                                    null,
                                    userDetails.getAuthorities()
                            );

                    authToken.setDetails(
                            new WebAuthenticationDetailsSource()
                                    .buildDetails(request)
                    );

                    SecurityContextHolder.getContext()
                            .setAuthentication(authToken);
                }
            }

        } catch (Exception ex) {

            /*
             * On conserve le rejet des tokens invalides.
             * Le journal permet maintenant d'identifier la cause
             * au lieu de masquer silencieusement l'erreur.
             */
            log.error(
                    "Échec authentification JWT pour {} : {}",
                    request.getRequestURI(),
                    ex.getMessage(),
                    ex
            );

            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
