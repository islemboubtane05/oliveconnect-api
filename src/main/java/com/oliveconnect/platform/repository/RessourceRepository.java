package com.oliveconnect.platform.repository;

import com.oliveconnect.platform.entity.Ressource;
import com.oliveconnect.platform.entity.enums.StatutRessource;
import com.oliveconnect.platform.entity.enums.TypeRessource;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface RessourceRepository extends MongoRepository<Ressource, String> {
    List<Ressource> findByTypeAndStatut(TypeRessource type, StatutRessource statut);
    List<Ressource> findByType(TypeRessource type);
    List<Ressource> findByStatut(StatutRessource statut);
}
