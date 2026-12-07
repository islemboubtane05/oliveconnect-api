
package com.oliveconnect.platform.repository;

import com.oliveconnect.platform.entity.ProfilResponsable;
import com.oliveconnect.platform.entity.ProfilResponsableCollecte;
import com.oliveconnect.platform.entity.enums.TypeResponsable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ProfilResponsableRepository
        extends MongoRepository<ProfilResponsable, String> {

    // Méthode existante : utilisée par AdminUtilisateurService,
    // CurrentUserService et TourneeService.
    Optional<ProfilResponsable> findByUtilisateurId(String utilisateurId);

    // Récupération typée du profil concret du responsable de collecte.
    Optional<ProfilResponsableCollecte> findByUtilisateurIdAndTypeResponsable(
            String utilisateurId,
            TypeResponsable typeResponsable
    );

    // Méthodes typées existantes.
    <T extends ProfilResponsable> Optional<T> findFirstByTypeResponsable(
            TypeResponsable type,
            Class<T> clazz
    );

    <T extends ProfilResponsable> List<T> findByTypeResponsableAndZoneAffectee(
            TypeResponsable type,
            String zone,
            Class<T> clazz
    );
}
