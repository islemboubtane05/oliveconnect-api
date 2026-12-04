package com.oliveconnect.platform.security;

import com.oliveconnect.platform.entity.ProfilAgriculteur;
import com.oliveconnect.platform.entity.ProfilResponsable;
import com.oliveconnect.platform.exception.ForbiddenException;
import com.oliveconnect.platform.exception.ResourceNotFoundException;
import com.oliveconnect.platform.model.Utilisateur;
import com.oliveconnect.platform.repository.ProfilAgriculteurRepository;
import com.oliveconnect.platform.repository.ProfilResponsableRepository;
import com.oliveconnect.platform.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final UtilisateurRepository utilisateurRepository;
    private final ProfilAgriculteurRepository profilAgriculteurRepository;
    private final ProfilResponsableRepository profilResponsableRepository;

    public Utilisateur getCurrentUtilisateur() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new ForbiddenException("Utilisateur non authentifié");
        }
        return utilisateurRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé: " + auth.getName()));
    }

    public String getCurrentUserId() {
        return getCurrentUtilisateur().getId();
    }

    public String getAgriculteurId() {
        String userId = getCurrentUserId();
        return profilAgriculteurRepository.findByUtilisateurId(userId)
                .map(ProfilAgriculteur::getId)
                .orElseThrow(() -> new ForbiddenException("Profil agriculteur introuvable pour cet utilisateur"));
    }

    public ProfilResponsable getResponsableProfile() {
        String userId = getCurrentUserId();
        return profilResponsableRepository.findByUtilisateurId(userId)
                .orElseThrow(() -> new ForbiddenException("Profil responsable introuvable pour cet utilisateur"));
    }
}
