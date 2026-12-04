package com.oliveconnect.platform.repository;

import com.oliveconnect.platform.entity.Tournee;
import com.oliveconnect.platform.entity.enums.StatutTournee;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface TourneeRepository extends MongoRepository<Tournee, String> {
    List<Tournee> findByChefEquipeId(String chefEquipeId);
    List<Tournee> findByVergerConcerneIdIn(List<String> vergerIds);
    boolean existsByRessourcesRessourceIdAndStatutIn(String ressourceId, List<StatutTournee> statuts);
}
