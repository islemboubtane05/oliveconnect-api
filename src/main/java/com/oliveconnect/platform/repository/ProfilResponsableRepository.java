package com.oliveconnect.platform.repository;

import com.oliveconnect.platform.entity.ProfilResponsable;
import com.oliveconnect.platform.entity.enums.Role;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ProfilResponsableRepository extends MongoRepository<ProfilResponsable, String> {
    Optional<ProfilResponsable> findByUtilisateurId(String utilisateurId);
    List<ProfilResponsable> findByRoleAndZoneAffectee(Role role, String zoneAffectee);
    Optional<ProfilResponsable> findFirstByRole(Role role);
}
