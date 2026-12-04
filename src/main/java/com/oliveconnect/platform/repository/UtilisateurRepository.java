package com.oliveconnect.platform.repository;

import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutCompte;
import com.oliveconnect.platform.model.Utilisateur;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface UtilisateurRepository extends MongoRepository<Utilisateur, String> {
    Optional<Utilisateur> findByEmail(String email);
    List<Utilisateur> findByRole(Role role);
    List<Utilisateur> findByStatutCompte(StatutCompte statutCompte);
    List<Utilisateur> findByRoleAndStatutCompte(Role role, StatutCompte statutCompte);
}
