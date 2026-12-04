package com.oliveconnect.platform.repository;

import com.oliveconnect.platform.entity.DeclarationCollecte;
import com.oliveconnect.platform.entity.enums.StatutDeclaration;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface DeclarationCollecteRepository extends MongoRepository<DeclarationCollecte, String> {
    List<DeclarationCollecte> findByAgriculteurId(String agriculteurId);
    List<DeclarationCollecte> findByVergerZone(String zone);
    List<DeclarationCollecte> findByVergerIdAndStatutActuelIn(String vergerId, List<StatutDeclaration> statuts);
    List<DeclarationCollecte> findByTourneeId(String tourneeId);
}
