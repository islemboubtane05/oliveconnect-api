package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.request.CreateStaffUserRequest;
import com.oliveconnect.platform.dto.response.UtilisateurResponse;
import com.oliveconnect.platform.entity.*;
import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutCompte;
import com.oliveconnect.platform.entity.enums.TypeResponsable;
import com.oliveconnect.platform.exception.ConflictException;
import com.oliveconnect.platform.exception.ResourceNotFoundException;
import com.oliveconnect.platform.model.Utilisateur;
import com.oliveconnect.platform.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdminUtilisateurService {

    private final UtilisateurRepository utilisateurRepository;
    private final ProfilAgriculteurRepository profilAgriculteurRepository;
    private final ProfilResponsableRepository profilResponsableRepository;
    private final AdministrateurRepository administrateurRepository;
    private final PasswordEncoder passwordEncoder;

    // 1. Méthode pour lister les utilisateurs (utilisée par le Controller)
    public List<UtilisateurResponse> listUsers(Role role, StatutCompte statut) {
        List<Utilisateur> users;
        if (role != null && statut != null) {
            users = utilisateurRepository.findByRoleAndStatutCompte(role, statut);
        } else if (role != null) {
            users = utilisateurRepository.findByRole(role);
        } else if (statut != null) {
            users = utilisateurRepository.findByStatutCompte(statut);
        } else {
            users = utilisateurRepository.findAll();
        }
        return users.stream().map(this::toResponseWithoutProfile).toList();
    }

    // 2. Méthode pour mettre à jour le statut (utilisée par le Controller)
    public UtilisateurResponse updateStatut(String id, StatutCompte statutCompte) {
        Utilisateur utilisateur = utilisateurRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable: " + id));
        utilisateur.setStatutCompte(statutCompte);
        Utilisateur saved = utilisateurRepository.save(utilisateur);
        return toResponseWithoutProfile(saved);
    }

    // 3. Méthode pour récupérer son propre profil
    public UtilisateurResponse getMeWithProfile(Utilisateur utilisateur) {
        Object profil = switch (utilisateur.getRole()) {
            case AGRICULTEUR -> profilAgriculteurRepository.findByUtilisateurId(utilisateur.getId()).orElse(null);
            case ADMINISTRATEUR -> administrateurRepository.findByUtilisateurId(utilisateur.getId()).orElse(null);
            case RESPONSABLE -> profilResponsableRepository.findByUtilisateurId(utilisateur.getId()).orElse(null);
        };
        return UtilisateurResponse.builder()
                .id(utilisateur.getId())
                .nomComplet(utilisateur.getNomComplet())
                .email(utilisateur.getEmail())
                .role(utilisateur.getRole())
                .statutCompte(utilisateur.getStatutCompte())
                .profil(profil)
                .build();
    }

    // 4. Méthode pour créer un utilisateur
    public UtilisateurResponse createUser(CreateStaffUserRequest request) {
        if (utilisateurRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new ConflictException("Cet email est déjà utilisé.");
        }

        Utilisateur saved = utilisateurRepository.save(Utilisateur.builder()
                .nomComplet(request.getNomComplet())
                .email(request.getEmail())
                .motDePasseHash(passwordEncoder.encode(request.getMotDePasse()))
                .role(request.getRole())
                .statutCompte(StatutCompte.ACTIF)
                .build());

        Object profil = createProfileForRole(saved, request);
        return UtilisateurResponse.builder()
                .id(saved.getId())
                .nomComplet(saved.getNomComplet())
                .email(saved.getEmail())
                .role(saved.getRole())
                .statutCompte(saved.getStatutCompte())
                .profil(profil)
                .build();
    }

    // [CHANGEMENT] Dispatch dynamique : instancie la sous-classe exacte selon le TypeResponsable.
    private Object createProfileForRole(Utilisateur saved, CreateStaffUserRequest request) {
        return switch (saved.getRole()) {
            case AGRICULTEUR -> profilAgriculteurRepository.save(ProfilAgriculteur.builder()
                    .utilisateurId(saved.getId())
                    .numeroAdherent("ADH-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                    .region(request.getRegion() != null ? request.getRegion() : "Sfax")
                    .build());
            case ADMINISTRATEUR -> administrateurRepository.save(Administrateur.builder()
                    .utilisateurId(saved.getId())
                    .niveauAdmin(request.getNiveauAdmin() != null ? request.getNiveauAdmin() : "ADMIN")
                    .permissions(List.of("GERER_COMPTES"))
                    .build());
            case RESPONSABLE -> {
                TypeResponsable type = request.getTypeResponsable();
                if (type == null) throw new IllegalArgumentException("Type de responsable obligatoire.");
                yield switch (type) {
                    case RESPONSABLE_COLLECTE -> profilResponsableRepository.save(ProfilResponsableCollecte.builder()
                            .utilisateurId(saved.getId()).typeResponsable(type)
                            .zoneAffectee(request.getZoneAffectee()).demandesEnAttente(0).build());
                    case CHEF_EQUIPE -> profilResponsableRepository.save(ProfilChefEquipe.builder()
                            .utilisateurId(saved.getId()).typeResponsable(type)
                            .zoneAffectee(request.getZoneAffectee()).build());
                    case RESPONSABLE_LOGISTIQUE -> profilResponsableRepository.save(ProfilResponsableLogistique.builder()
                            .utilisateurId(saved.getId()).typeResponsable(type)
                            .zoneAffectee(request.getZoneAffectee())
                            .entrepotPrincipal(new ProfilResponsableLogistique.EntrepotPrincipal("Entrepôt Central", null)).build());
                    case RESPONSABLE_PRESSOIR -> profilResponsableRepository.save(ProfilResponsablePressoir.builder()
                            .utilisateurId(saved.getId()).typeResponsable(type)
                            .zoneAffectee(request.getZoneAffectee())
                            .nomPressoir(request.getNomPressoir()).capaciteTotale(0.0).capaciteDisponible(0.0).build());
                };
            }
        };
    }

    // Méthode utilitaire pour convertir l'entité en DTO sans le profil
    private UtilisateurResponse toResponseWithoutProfile(Utilisateur u) {
        return UtilisateurResponse.builder()
                .id(u.getId())
                .nomComplet(u.getNomComplet())
                .email(u.getEmail())
                .role(u.getRole())
                .statutCompte(u.getStatutCompte())
                .build();
    }
}