package com.oliveconnect.platform.repository;

import com.oliveconnect.platform.entity.Verger;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface VergerRepository extends MongoRepository<Verger, String> {
    List<Verger> findByAgriculteurId(String agriculteurId);
    List<Verger> findByZone(String zone);
}
