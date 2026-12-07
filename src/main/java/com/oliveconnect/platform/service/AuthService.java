
package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.AuthResponse;
import com.oliveconnect.platform.dto.LoginRequest;
import com.oliveconnect.platform.dto.RegisterRequest;
import com.oliveconnect.platform.entity.ProfilAgriculteur;
import com.oliveconnect.platform.entity.ProfilResponsable;
import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutCompte;
import com.oliveconnect.platform.entity.enums.TypeResponsable;
import com.oliveconnect.platform.exception.ConflictException;
import com.oliveconnect.platform.exception.ForbiddenException;
import com.oliveconnect.platform.model.Utilisateur;
import com.oliveconnect.platform.repository.ProfilAgriculteurRepository;
import com.oliveconnect.platform.repository.ProfilResponsableRepository;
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
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;


import java.util.Collections;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UtilisateurRepository utilisateurRepository;
    private final ProfilAgriculteurRepository profilAgriculteurRepository;
    private final MongoTemplate mongoTemplate;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public String register(RegisterRequest request) {
        if (utilisateurRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new ConflictException("Cet email est déjà utilisé.");
        }

        Utilisateur utilisateur = Utilisateur.builder()
                .nomComplet(request.getNomComplet())
                .email(request.getEmail())
                .motDePasseHash(passwordEncoder.encode(request.getMotDePasse()))
                .role(Role.AGRICULTEUR)
                .statutCompte(StatutCompte.EN_ATTENTE)
                .build();

        Utilisateur saved = utilisateurRepository.save(utilisateur);

        ProfilAgriculteur profil = ProfilAgriculteur.builder()
                .utilisateurId(saved.getId())
                .numeroAdherent("ADH-" + UUID.randomUUID()
                        .toString().substring(0, 8).toUpperCase())
                .region(request.getRegion() != null && !request.getRegion().isBlank()
                        ? request.getRegion()
                        : "Sfax")
                .build();

        profilAgriculteurRepository.save(profil);

        return "Utilisateur enregistré avec succès (en attente d'activation) !";
    }

    public AuthResponse login(LoginRequest request) {

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getMotDePasse()
                )
        );

        Utilisateur utilisateur = utilisateurRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur non trouvé"));

        if (utilisateur.getStatutCompte() != StatutCompte.ACTIF) {
            throw new ForbiddenException(
                    "Compte non actif (" + utilisateur.getStatutCompte()
                            + "). Contactez un administrateur."
            );
        }

        TypeResponsable typeResponsable = null;

        if (utilisateur.getRole() == Role.RESPONSABLE) {

            Query query = new Query(
                    Criteria.where("utilisateurId").is(utilisateur.getId())
            );

            Document profil = mongoTemplate.findOne(
                    query,
                    Document.class,
                    "profils_responsables"
            );

            if (profil == null) {
                throw new ForbiddenException(
                        "Aucun profil responsable n'est associé à ce compte"
                );
            }

            String type = profil.getString("typeResponsable");

            if (type == null || type.isBlank()) {
                throw new ForbiddenException(
                        "Le type de ce profil responsable n'est pas renseigné"
                );
            }

            try {
                typeResponsable = TypeResponsable.valueOf(type);
            } catch (IllegalArgumentException ex) {
                throw new ForbiddenException(
                        "Le type de profil responsable est invalide : " + type
                );
            }
        }

        UserDetails userDetails = new User(
                utilisateur.getEmail(),
                utilisateur.getMotDePasseHash(),
                Collections.singleton(
                        () -> "ROLE_" + utilisateur.getRole().name()
                )
        );

        String jwtToken = jwtService.generateToken(userDetails);

        return AuthResponse.builder()
                .token(jwtToken)
                .role(utilisateur.getRole().name())
                .nomComplet(utilisateur.getNomComplet())
                .typeResponsable(typeResponsable)
                .build();
    }
}
