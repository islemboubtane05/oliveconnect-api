package com.oliveconnect.platform.repository;

import com.oliveconnect.platform.entity.Administrateur;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface AdministrateurRepository extends MongoRepository<Administrateur, String> {
    Optional<Administrateur> findByUtilisateurId(String utilisateurId);
}
