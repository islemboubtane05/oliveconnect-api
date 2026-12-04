package com.oliveconnect.platform.repository;

import com.oliveconnect.platform.entity.ReceptionPressoir;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ReceptionPressoirRepository extends MongoRepository<ReceptionPressoir, String> {
    Optional<ReceptionPressoir> findByTourneeId(String tourneeId);
    boolean existsByTourneeId(String tourneeId);
    List<ReceptionPressoir> findByDateReceptionBetween(Instant from, Instant to);
}
