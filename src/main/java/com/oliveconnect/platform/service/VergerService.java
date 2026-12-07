package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.request.MaturiteReportRequest;
import com.oliveconnect.platform.dto.request.VergerRequest;
import com.oliveconnect.platform.dto.response.PublicVergerResponse;
import com.oliveconnect.platform.dto.response.VergerResponse;
import com.oliveconnect.platform.entity.ProfilResponsable;
import com.oliveconnect.platform.entity.Verger;
import com.oliveconnect.platform.entity.enums.IndiceMaturite;
import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutDeclaration;
import com.oliveconnect.platform.entity.enums.StatutRecolte;
import com.oliveconnect.platform.entity.enums.TypeNotification;
import com.oliveconnect.platform.exception.ConflictException;
import com.oliveconnect.platform.exception.ForbiddenException;
import com.oliveconnect.platform.exception.ResourceNotFoundException;
import com.oliveconnect.platform.mapper.VergerMapper;
import com.oliveconnect.platform.model.Utilisateur;
import com.oliveconnect.platform.repository.DeclarationCollecteRepository;
import com.oliveconnect.platform.repository.VergerRepository;
import com.oliveconnect.platform.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.geo.Point;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VergerService {

    private static final List<StatutDeclaration> OPEN_DECLARATION_STATUTS = List.of(
            StatutDeclaration.SOUMISE,
            StatutDeclaration.VALIDEE,
            StatutDeclaration.PLANIFIEE,
            StatutDeclaration.EN_COURS
    );

    private final VergerRepository vergerRepository;
    private final DeclarationCollecteRepository declarationCollecteRepository;
    private final CurrentUserService currentUserService;
    private final MongoTemplate mongoTemplate;
    private final NotificationService notificationService;

    public List<PublicVergerResponse> listPublic(
            String zone,
            String variete,
            StatutRecolte statutRecolte,
            IndiceMaturite indice
    ) {
        Query query = new Query();
        if (zone != null && !zone.isBlank()) {
            query.addCriteria(Criteria.where("zone").is(zone));
        }
        if (variete != null && !variete.isBlank()) {
            query.addCriteria(Criteria.where("variete").is(variete));
        }
        if (statutRecolte != null) {
            query.addCriteria(Criteria.where("statutRecolte").is(statutRecolte));
        }
        if (indice != null) {
            query.addCriteria(Criteria.where("derniereMaturite.indice").is(indice));
        }
        return mongoTemplate.find(query, Verger.class).stream()
                .map(VergerMapper::toPublicResponse)
                .toList();
    }

    public List<PublicVergerResponse> findNear(double lng, double lat, double radiusKm) {
        double radiusMeters = radiusKm * 1000.0;
        Query query = new Query(Criteria.where("localisation")
                .nearSphere(new Point(lng, lat))
                .maxDistance(radiusMeters / 6378137.0));
        return mongoTemplate.find(query, Verger.class).stream()
                .map(VergerMapper::toPublicResponse)
                .toList();
    }

    public List<VergerResponse> listAuthorized() {
        Utilisateur current = currentUserService.getCurrentUtilisateur();
        List<Verger> vergers;
        if (current.getRole() == Role.AGRICULTEUR) {
            String agriId = currentUserService.getAgriculteurId();
            vergers = vergerRepository.findByAgriculteurId(agriId);
        }
        // [CHANGEMENT] Vérification du rôle principal RESPONSABLE (et plus RESPONSABLE_COLLECTE)
        else if (current.getRole() == Role.RESPONSABLE) {
            ProfilResponsable profil = currentUserService.getResponsableProfile();
            vergers = vergerRepository.findByZone(profil.getZoneAffectee());
        } else {
            vergers = vergerRepository.findAll();
        }
        return vergers.stream().map(VergerMapper::toResponse).toList();
    }

    public VergerResponse getById(String id) {
        Verger verger = findOrThrow(id);
        checkReadAccess(verger);
        return VergerMapper.toResponse(verger);
    }

    public VergerResponse create(VergerRequest request) {
        String agriId = currentUserService.getAgriculteurId();
        Verger verger = Verger.builder()
                .nom(request.getNom())
                .zone(request.getZone())
                .variete(request.getVariete())
                .localisation(new GeoJsonPoint(request.getLongitude(), request.getLatitude()))
                .agriculteurId(agriId)
                .statutRecolte(StatutRecolte.EN_PRODUCTION)
                .historique(new ArrayList<>())
                .build();
        return VergerMapper.toResponse(vergerRepository.save(verger));
    }

    public VergerResponse update(String id, VergerRequest request) {
        Verger verger = findOrThrow(id);
        checkOwnerAccess(verger);
        verger.setNom(request.getNom());
        verger.setZone(request.getZone());
        verger.setVariete(request.getVariete());
        verger.setLocalisation(new GeoJsonPoint(request.getLongitude(), request.getLatitude()));
        return VergerMapper.toResponse(vergerRepository.save(verger));
    }

    public void delete(String id) {
        Verger verger = findOrThrow(id);
        checkOwnerAccess(verger);
        boolean hasOpenDeclarations = !declarationCollecteRepository
                .findByVergerIdAndStatutActuelIn(id, OPEN_DECLARATION_STATUTS)
                .isEmpty();
        if (hasOpenDeclarations) {
            throw new ConflictException("Impossible de supprimer le verger: une déclaration ouverte existe.");
        }
        vergerRepository.delete(verger);
    }

    public VergerResponse reportMaturite(String id, MaturiteReportRequest request) {
        Verger verger = findOrThrow(id);
        Utilisateur current = currentUserService.getCurrentUtilisateur();
        if (current.getRole() == Role.AGRICULTEUR) {
            checkOwnerAccess(verger);
        }

        verger.setDerniereMaturite(Verger.DerniereMaturite.builder()
                .indice(request.getIndice())
                .dateSignalement(java.time.Instant.now())
                .build());

        if (request.getIndice() == IndiceMaturite.OPTIMALE
                && verger.getStatutRecolte() == StatutRecolte.EN_PRODUCTION) {
            verger.setStatutRecolte(StatutRecolte.PRET_A_RECOLTER);
        }

        Verger saved = vergerRepository.save(verger);
        String msg = "Maturité " + request.getIndice() + " signalée pour " + verger.getNom();
        if (request.getProbleme() != null && !request.getProbleme().isBlank()) {
            msg += " — Problème: " + request.getProbleme();
        }
        notificationService.notifyZoneResponsablesCollecte(
                verger.getZone(),
                TypeNotification.MATURITE_SIGNALEE,
                msg,
                "VERGER",
                verger.getId()
        );
        return VergerMapper.toResponse(saved);
    }

    private Verger findOrThrow(String id) {
        return vergerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Verger introuvable: " + id));
    }

    private void checkOwnerAccess(Verger verger) {
        String agriId = currentUserService.getAgriculteurId();
        if (!agriId.equals(verger.getAgriculteurId())) {
            throw new ForbiddenException("Vous n'êtes pas propriétaire de ce verger.");
        }
    }

    private void checkReadAccess(Verger verger) {
        Utilisateur current = currentUserService.getCurrentUtilisateur();
        if (current.getRole() == Role.ADMINISTRATEUR) {
            return;
        }
        if (current.getRole() == Role.AGRICULTEUR) {
            checkOwnerAccess(verger);
            return;
        }
        // [CHANGEMENT] Vérification du rôle principal RESPONSABLE (et plus RESPONSABLE_COLLECTE)
        if (current.getRole() == Role.RESPONSABLE) {
            ProfilResponsable profil = currentUserService.getResponsableProfile();
            if (!verger.getZone().equals(profil.getZoneAffectee())) {
                throw new ForbiddenException("Ce verger n'appartient pas à votre zone.");
            }
            return;
        }
        throw new ForbiddenException("Accès refusé à ce verger.");
    }
}