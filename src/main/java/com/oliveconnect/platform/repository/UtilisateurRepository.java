package com.oliveconnect.platform.repository;

import com.oliveconnect.platform.model.Utilisateur;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface UtilisateurRepository extends MongoRepository<Utilisateur, String> {

    // Spring Data génère automatiquement la requête MongoDB pour chercher par email
    Optional<Utilisateur> findByEmail(String email);
}