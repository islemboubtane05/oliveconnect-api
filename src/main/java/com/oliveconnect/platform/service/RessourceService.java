package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.request.RessourceRequest;
import com.oliveconnect.platform.dto.response.RessourceResponse;
import com.oliveconnect.platform.entity.Ressource;
import com.oliveconnect.platform.entity.Tournee;
import com.oliveconnect.platform.entity.enums.StatutRessource;
import com.oliveconnect.platform.entity.enums.TypeRessource;
import com.oliveconnect.platform.exception.ConflictException;
import com.oliveconnect.platform.exception.InvalidStateException;
import com.oliveconnect.platform.exception.ResourceNotFoundException;
import com.oliveconnect.platform.mapper.RessourceMapper;
import com.oliveconnect.platform.repository.RessourceRepository;
import com.oliveconnect.platform.repository.TourneeRepository;
import com.oliveconnect.platform.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RessourceService {

    private final RessourceRepository ressourceRepository;
    private final TourneeRepository tourneeRepository;
    private final CurrentUserService currentUserService;

    public List<RessourceResponse> list(TypeRessource type, StatutRessource statut) {
        List<Ressource> list;
        if (type != null && statut != null) {
            list = ressourceRepository.findByTypeAndStatut(type, statut);
        } else if (type != null) {
            list = ressourceRepository.findByType(type);
        } else if (statut != null) {
            list = ressourceRepository.findByStatut(statut);
        } else {
            list = ressourceRepository.findAll();
        }
        return list.stream().map(RessourceMapper::toResponse).toList();
    }

    public RessourceResponse create(RessourceRequest request) {
        validateCapacite(request.getType(), request.getCapacite());
        Ressource ressource = Ressource.builder()
                .type(request.getType())
                .nom(request.getNom())
                .statut(StatutRessource.DISPONIBLE)
                .capacite(request.getCapacite())
                .gestionnaireId(currentUserService.getCurrentUserId())
                .nomEntrepot(request.getNomEntrepot())
                .build();
        return RessourceMapper.toResponse(ressourceRepository.save(ressource));
    }

    public RessourceResponse update(String id, RessourceRequest request) {
        validateCapacite(request.getType(), request.getCapacite());
        Ressource ressource = findOrThrow(id);
        ressource.setType(request.getType());
        ressource.setNom(request.getNom());
        ressource.setCapacite(request.getCapacite());
        ressource.setNomEntrepot(request.getNomEntrepot());
        return RessourceMapper.toResponse(ressourceRepository.save(ressource));
    }

    public void delete(String id) {
        Ressource ressource = findOrThrow(id);
        if (ressource.getStatut() == StatutRessource.AFFECTEE) {
            throw new ConflictException("Impossible de supprimer une ressource AFFECTEE.");
        }
        ressourceRepository.delete(ressource);
    }

    public RessourceResponse updateStatut(String id, StatutRessource newStatut) {
        if (newStatut != StatutRessource.DISPONIBLE && newStatut != StatutRessource.MAINTENANCE) {
            throw new IllegalArgumentException("Statut autorisé: DISPONIBLE ou MAINTENANCE uniquement.");
        }
        Ressource ressource = findOrThrow(id);
        if (ressource.getStatut() == StatutRessource.AFFECTEE) {
            throw new InvalidStateException("Impossible de modifier manuellement le statut d'une ressource AFFECTEE.");
        }
        ressource.setStatut(newStatut);
        return RessourceMapper.toResponse(ressourceRepository.save(ressource));
    }

    public List<Tournee> calendrier(Instant from, Instant to, String ressourceId, TypeRessource type) {
        return tourneeRepository.findAll().stream()
                .filter(t -> overlaps(t, from, to))
                .filter(t -> ressourceId == null || (t.getRessources() != null
                        && t.getRessources().stream().anyMatch(r -> ressourceId.equals(r.getRessourceId()))))
                .filter(t -> type == null || (t.getRessources() != null
                        && t.getRessources().stream().anyMatch(r -> type == r.getType())))
                .toList();
    }

    private boolean overlaps(Tournee t, Instant from, Instant to) {
        Instant start = t.getDateDebut();
        Instant end = t.getDateFin() != null ? t.getDateFin() : start;
        if (from != null && end != null && end.isBefore(from)) {
            return false;
        }
        if (to != null && start != null && start.isAfter(to)) {
            return false;
        }
        return true;
    }

    private void validateCapacite(TypeRessource type, Double capacite) {
        if (type == TypeRessource.BENNE && (capacite == null || capacite <= 0)) {
            throw new IllegalArgumentException("Une BENNE doit avoir une capacité positive.");
        }
    }

    private Ressource findOrThrow(String id) {
        return ressourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ressource introuvable: " + id));
    }
}
