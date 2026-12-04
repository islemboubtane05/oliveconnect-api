package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.request.ReceptionRequest;
import com.oliveconnect.platform.dto.response.ReceptionResponse;
import com.oliveconnect.platform.entity.ProfilResponsable;
import com.oliveconnect.platform.entity.ReceptionPressoir;
import com.oliveconnect.platform.entity.Tournee;
import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutTournee;
import com.oliveconnect.platform.exception.ConflictException;
import com.oliveconnect.platform.exception.InvalidStateException;
import com.oliveconnect.platform.exception.ResourceNotFoundException;
import com.oliveconnect.platform.repository.ProfilResponsableRepository;
import com.oliveconnect.platform.repository.ReceptionPressoirRepository;
import com.oliveconnect.platform.repository.TourneeRepository;
import com.oliveconnect.platform.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PressoirService {

    private final ReceptionPressoirRepository receptionRepository;
    private final TourneeRepository tourneeRepository;
    private final ProfilResponsableRepository profilResponsableRepository;
    private final CurrentUserService currentUserService;
    private final MongoTemplate mongoTemplate;

    @Transactional
    public ReceptionResponse createReception(ReceptionRequest request) {
        Tournee tournee = tourneeRepository.findById(request.getTourneeId())
                .orElseThrow(() -> new ResourceNotFoundException("Tournée introuvable: " + request.getTourneeId()));

        if (tournee.getStatut() != StatutTournee.EN_COURS && tournee.getStatut() != StatutTournee.TERMINEE) {
            throw new InvalidStateException("Réception autorisée uniquement pour une tournée EN_COURS ou TERMINEE.");
        }
        if (receptionRepository.existsByTourneeId(tournee.getId())) {
            throw new ConflictException("Une réception existe déjà pour la tournée " + tournee.getId());
        }

        ProfilResponsable pressoirProfil = currentUserService.getResponsableProfile();
        Query query = new Query(Criteria.where("_id").is(pressoirProfil.getId())
                .and("capaciteDisponible").gte(request.getPoidsTotalKg()));
        Update update = new Update().inc("capaciteDisponible", -request.getPoidsTotalKg());
        ProfilResponsable updated = mongoTemplate.findAndModify(
                query, update, FindAndModifyOptions.options().returnNew(true), ProfilResponsable.class);

        if (updated == null) {
            throw new ConflictException("Capacité disponible insuffisante au pressoir.");
        }

        ReceptionPressoir reception = ReceptionPressoir.builder()
                .tourneeId(tournee.getId())
                .vergerNom(tournee.getVergerConcerne() != null ? tournee.getVergerConcerne().getNom() : null)
                .poidsTotalKg(request.getPoidsTotalKg())
                .qualite(request.getQualite())
                .dateReception(Instant.now())
                .build();

        return toResponse(receptionRepository.save(reception));
    }

    public List<ReceptionResponse> listReceptions(Instant from, Instant to) {
        List<ReceptionPressoir> list = (from != null && to != null)
                ? receptionRepository.findByDateReceptionBetween(from, to)
                : receptionRepository.findAll();
        return list.stream().map(this::toResponse).toList();
    }

    public Map<String, Object> getCapacite() {
        ProfilResponsable pressoir = profilResponsableRepository.findFirstByRole(Role.RESPONSABLE_PRESSOIR)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun profil pressoir configuré."));
        return Map.of(
                "pressoirId", pressoir.getPressoirId() != null ? pressoir.getPressoirId() : pressoir.getId(),
                "capaciteDisponible", pressoir.getCapaciteDisponible() != null ? pressoir.getCapaciteDisponible() : 0.0
        );
    }

    public Map<String, Object> updateCapacite(Double capaciteDisponible) {
        ProfilResponsable pressoir = currentUserService.getResponsableProfile();
        pressoir.setCapaciteDisponible(capaciteDisponible);
        ProfilResponsable saved = profilResponsableRepository.save(pressoir);
        return Map.of(
                "pressoirId", saved.getPressoirId() != null ? saved.getPressoirId() : saved.getId(),
                "capaciteDisponible", saved.getCapaciteDisponible()
        );
    }

    private ReceptionResponse toResponse(ReceptionPressoir r) {
        return ReceptionResponse.builder()
                .id(r.getId())
                .tourneeId(r.getTourneeId())
                .vergerNom(r.getVergerNom())
                .poidsTotalKg(r.getPoidsTotalKg())
                .qualite(r.getQualite())
                .dateReception(r.getDateReception())
                .build();
    }
}
