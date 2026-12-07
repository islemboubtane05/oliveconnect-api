package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.request.ReceptionRequest;
import com.oliveconnect.platform.dto.response.ReceptionResponse;
import com.oliveconnect.platform.entity.ProfilResponsable;
import com.oliveconnect.platform.entity.ProfilResponsablePressoir;
import com.oliveconnect.platform.entity.ReceptionPressoir;
import com.oliveconnect.platform.entity.Tournee;
import com.oliveconnect.platform.entity.enums.StatutTournee;
import com.oliveconnect.platform.entity.enums.TypeResponsable;
import com.oliveconnect.platform.exception.*;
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
                .orElseThrow(() -> new ResourceNotFoundException("Tournée introuvable."));

        if (tournee.getStatut() != StatutTournee.EN_COURS && tournee.getStatut() != StatutTournee.TERMINEE) {
            throw new InvalidStateException("Réception autorisée uniquement pour une tournée EN_COURS ou TERMINEE.");
        }
        if (receptionRepository.existsByTourneeId(tournee.getId())) {
            throw new ConflictException("Une réception existe déjà pour cette tournée.");
        }

        // [CHANGEMENT] Cast typé pour accéder à capaciteDisponible (plus de classe Pressoir séparée).
        ProfilResponsablePressoir pressoirProfil = (ProfilResponsablePressoir) currentUserService.getResponsableProfile();

        Query query = new Query(Criteria.where("_id").is(pressoirProfil.getId())
                .and("capaciteDisponible").gte(request.getPoidsTotalKg()));
        Update update = new Update().inc("capaciteDisponible", -request.getPoidsTotalKg());

        ProfilResponsablePressoir updated = mongoTemplate.findAndModify(
                query, update, FindAndModifyOptions.options().returnNew(true), ProfilResponsablePressoir.class);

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
        // [CHANGEMENT] Recherche typée sur la sous-classe (plus de getPressoirId()).
        ProfilResponsablePressoir pressoir = profilResponsableRepository
                .findFirstByTypeResponsable(TypeResponsable.RESPONSABLE_PRESSOIR, ProfilResponsablePressoir.class)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun profil pressoir configuré."));
        return Map.of(
                "pressoirId", pressoir.getId(),
                "nomPressoir", pressoir.getNomPressoir(),
                "capaciteDisponible", pressoir.getCapaciteDisponible() != null ? pressoir.getCapaciteDisponible() : 0.0
        );
    }

    public Map<String, Object> updateCapacite(Double capaciteDisponible) {
        ProfilResponsable profil = currentUserService.getResponsableProfile();
        // [CHANGEMENT] Vérification du type exact avec instanceof.
        if (!(profil instanceof ProfilResponsablePressoir pressoir)) {
            throw new ForbiddenException("Action réservée au responsable du pressoir.");
        }
        pressoir.setCapaciteDisponible(capaciteDisponible);
        ProfilResponsablePressoir saved = profilResponsableRepository.save(pressoir);
        return Map.of(
                "pressoirId", saved.getId(),
                "nomPressoir", saved.getNomPressoir(),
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