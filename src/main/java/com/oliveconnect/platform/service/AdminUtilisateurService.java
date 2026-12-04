package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.request.CreateStaffUserRequest;
import com.oliveconnect.platform.dto.response.UtilisateurResponse;
import com.oliveconnect.platform.entity.Administrateur;
import com.oliveconnect.platform.entity.ProfilAgriculteur;
import com.oliveconnect.platform.entity.ProfilResponsable;
import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutCompte;
import com.oliveconnect.platform.exception.ConflictException;
import com.oliveconnect.platform.exception.ResourceNotFoundException;
import com.oliveconnect.platform.model.Utilisateur;
import com.oliveconnect.platform.repository.AdministrateurRepository;
import com.oliveconnect.platform.repository.ProfilAgriculteurRepository;
import com.oliveconnect.platform.repository.ProfilResponsableRepository;
import com.oliveconnect.platform.repository.UtilisateurRepository;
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

    public UtilisateurResponse updateStatut(String id, StatutCompte statutCompte) {
        Utilisateur utilisateur = utilisateurRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable: " + id));
        utilisateur.setStatutCompte(statutCompte);
        Utilisateur saved = utilisateurRepository.save(utilisateur);
        return toResponseWithoutProfile(saved);
    }

    public UtilisateurResponse getMeWithProfile(Utilisateur utilisateur) {
        Object profil = switch (utilisateur.getRole()) {
            case AGRICULTEUR -> profilAgriculteurRepository.findByUtilisateurId(utilisateur.getId()).orElse(null);
            case ADMINISTRATEUR -> administrateurRepository.findByUtilisateurId(utilisateur.getId()).orElse(null);
            default -> profilResponsableRepository.findByUtilisateurId(utilisateur.getId()).orElse(null);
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
            case RESPONSABLE_COLLECTE, CHEF_EQUIPE, RESPONSABLE_LOGISTIQUE, RESPONSABLE_PRESSOIR ->
                    profilResponsableRepository.save(ProfilResponsable.builder()
                            .utilisateurId(saved.getId())
                            .role(saved.getRole())
                            .zoneAffectee(request.getZoneAffectee())
                            .demandesEnAttente(saved.getRole() == Role.RESPONSABLE_COLLECTE ? 0 : null)
                            .pressoirId(request.getPressoirId())
                            .capaciteDisponible(request.getCapaciteDisponible())
                            .build());
        };
    }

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
