package com.oliveconnect.platform.repository;

import com.oliveconnect.platform.entity.ProfilAgriculteur;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface ProfilAgriculteurRepository extends MongoRepository<ProfilAgriculteur, String> {
    Optional<ProfilAgriculteur> findByUtilisateurId(String utilisateurId);
}
