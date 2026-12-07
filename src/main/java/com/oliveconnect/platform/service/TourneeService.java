package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.request.TourneeRequest;
import com.oliveconnect.platform.dto.response.TourneeResponse;
import com.oliveconnect.platform.entity.DeclarationCollecte;
import com.oliveconnect.platform.entity.ProfilChefEquipe;
import com.oliveconnect.platform.entity.ProfilResponsable;
import com.oliveconnect.platform.entity.Ressource;
import com.oliveconnect.platform.entity.Tournee;
import com.oliveconnect.platform.entity.Verger;
import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutDeclaration;
import com.oliveconnect.platform.entity.enums.StatutRecolte;
import com.oliveconnect.platform.entity.enums.StatutRessource;
import com.oliveconnect.platform.entity.enums.StatutTournee;
import com.oliveconnect.platform.entity.enums.TypeNotification;
import com.oliveconnect.platform.entity.enums.TypeRessource;
import com.oliveconnect.platform.exception.ConflictException;
import com.oliveconnect.platform.exception.ForbiddenException;
import com.oliveconnect.platform.exception.InvalidStateException;
import com.oliveconnect.platform.exception.ResourceNotFoundException;
import com.oliveconnect.platform.mapper.TourneeMapper;
import com.oliveconnect.platform.model.Utilisateur;
import com.oliveconnect.platform.repository.DeclarationCollecteRepository;
import com.oliveconnect.platform.repository.ProfilResponsableRepository;
import com.oliveconnect.platform.repository.RessourceRepository;
import com.oliveconnect.platform.repository.TourneeRepository;
import com.oliveconnect.platform.repository.UtilisateurRepository;
import com.oliveconnect.platform.repository.VergerRepository;
import com.oliveconnect.platform.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TourneeService {

    private static final List<StatutTournee> ACTIVE_TOURNEE_STATUTS = List.of(
            StatutTournee.PLANIFIEE, StatutTournee.EN_COURS
    );

    private final TourneeRepository tourneeRepository;
    private final VergerRepository vergerRepository;
    private final RessourceRepository ressourceRepository;
    private final DeclarationCollecteRepository declarationRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final ProfilResponsableRepository profilResponsableRepository;
    private final CurrentUserService currentUserService;
    private final NotificationService notificationService;

    @Transactional
    public TourneeResponse create(TourneeRequest request) {
        ProfilResponsable rc = currentUserService.getResponsableProfile();
        String rcUserId = currentUserService.getCurrentUserId();

        Verger verger = vergerRepository.findById(request.getVergerId())
                .orElseThrow(() -> new ResourceNotFoundException("Verger introuvable: " + request.getVergerId()));
        if (!rc.getZoneAffectee().equals(verger.getZone())) {
            throw new ForbiddenException("Ce verger n'appartient pas à votre zone.");
        }

        Utilisateur chefUser = utilisateurRepository.findById(request.getChefEquipeId())
                .orElseThrow(() -> new ResourceNotFoundException("Chef d'équipe introuvable: " + request.getChefEquipeId()));

        // [CHANGEMENT] Vérification du rôle principal RESPONSABLE (et plus CHEF_EQUIPE)
        if (chefUser.getRole() != Role.RESPONSABLE) {
            throw new IllegalArgumentException("L'utilisateur spécifié n'est pas un RESPONSABLE.");
        }

        ProfilResponsable chefProfil = profilResponsableRepository.findByUtilisateurId(chefUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Profil introuvable."));

        // [CHANGEMENT] Vérification du sous-type exact avec instanceof
        if (!(chefProfil instanceof ProfilChefEquipe chef)) {
            throw new IllegalArgumentException("L'utilisateur n'est pas un CHEF_EQUIPE.");
        }

        // [CHANGEMENT] Accès au champ tourneeEnCoursId de la sous-classe
        if (chef.getTourneeEnCoursId() != null) {
            throw new ConflictException("Ce chef d'équipe a déjà une tournée en cours.");
        }

        List<Ressource> ressources = validateAndLoadResources(request.getRessourceIds(), null);
        List<Tournee.RessourceSnapshot> snapshots = ressources.stream()
                .map(r -> Tournee.RessourceSnapshot.builder()
                        .ressourceId(r.getId())
                        .type(r.getType())
                        .nom(r.getNom())
                        .capacite(r.getCapacite())
                        .build())
                .toList();

        Tournee tournee = Tournee.builder()
                .dateDebut(request.getDateDebut())
                .statut(StatutTournee.PLANIFIEE)
                .chefEquipe(Tournee.ChefEquipeSnapshot.builder()
                        .id(chefUser.getId())
                        .nom(chefUser.getNomComplet())
                        .build())
                .chefEquipeId(chefUser.getId())
                .responsableCollecteId(rcUserId)
                .vergerConcerne(Tournee.VergerConcerneSnapshot.builder()
                        .id(verger.getId())
                        .nom(verger.getNom())
                        .build())
                .ressources(snapshots)
                .build();

        Tournee saved = tourneeRepository.save(tournee);

        ressources.forEach(r -> r.setStatut(StatutRessource.AFFECTEE));
        ressourceRepository.saveAll(ressources);

        linkDeclarations(request.getDeclarationIds(), saved.getId(), TypeNotification.TOURNEE_PLANIFIEE,
                "Une tournée a été planifiée pour votre verger " + verger.getNom() + ".");

        return TourneeMapper.toResponse(saved);
    }

    public Page<TourneeResponse> list(StatutTournee statut, Instant from, Instant to, int page, int size) {
        Utilisateur current = currentUserService.getCurrentUtilisateur();
        List<Tournee> all = tourneeRepository.findAll();

        // [CHANGEMENT] Vérification du rôle principal RESPONSABLE (et plus RESPONSABLE_COLLECTE)
        if (current.getRole() == Role.RESPONSABLE) {
            ProfilResponsable rc = currentUserService.getResponsableProfile();
            SetZoneFilterHelper helper = new SetZoneFilterHelper(vergerRepository, rc.getZoneAffectee());
            all = all.stream().filter(t -> helper.isInZone(t)).toList();
        }

        List<Tournee> filtered = all.stream()
                .filter(t -> statut == null || t.getStatut() == statut)
                .filter(t -> from == null || (t.getDateDebut() != null && !t.getDateDebut().isBefore(from)))
                .filter(t -> to == null || (t.getDateDebut() != null && !t.getDateDebut().isAfter(to)))
                .toList();
        return toPage(filtered, page, size);
    }

    public Page<TourneeResponse> listMine(int page, int size) {
        String chefId = currentUserService.getCurrentUserId();
        return toPage(tourneeRepository.findByChefEquipeId(chefId), page, size);
    }

    public Page<TourneeResponse> listForFarmer(int page, int size) {
        String agriId = currentUserService.getAgriculteurId();
        List<String> vergerIds = vergerRepository.findByAgriculteurId(agriId).stream()
                .map(Verger::getId)
                .toList();
        if (vergerIds.isEmpty()) {
            return Page.empty(PageRequest.of(page, size));
        }
        return toPage(tourneeRepository.findByVergerConcerneIdIn(vergerIds), page, size);
    }

    public TourneeResponse getById(String id) {
        Tournee t = findOrThrow(id);
        Utilisateur current = currentUserService.getCurrentUtilisateur();
        if (current.getRole() == Role.AGRICULTEUR) {
            String agriId = currentUserService.getAgriculteurId();
            boolean owns = t.getVergerConcerne() != null && vergerRepository.findById(t.getVergerConcerne().getId())
                    .map(v -> agriId.equals(v.getAgriculteurId()))
                    .orElse(false);
            if (!owns) {
                throw new ForbiddenException("Cette tournée ne concerne pas vos vergers.");
            }
        }
        return TourneeMapper.toResponse(t);
    }

    @Transactional
    public TourneeResponse update(String id, TourneeRequest request) {
        Tournee t = findOrThrow(id);
        if (t.getStatut() != StatutTournee.PLANIFIEE) {
            throw new InvalidStateException("Modification autorisée uniquement au statut PLANIFIEE.");
        }

        releaseResources(t);
        List<Ressource> newResources = validateAndLoadResources(request.getRessourceIds(), t.getId());
        newResources.forEach(r -> r.setStatut(StatutRessource.AFFECTEE));
        ressourceRepository.saveAll(newResources);

        t.setDateDebut(request.getDateDebut());
        t.setRessources(newResources.stream()
                .map(r -> Tournee.RessourceSnapshot.builder()
                        .ressourceId(r.getId())
                        .type(r.getType())
                        .nom(r.getNom())
                        .capacite(r.getCapacite())
                        .build())
                .toList());

        Tournee saved = tourneeRepository.save(t);
        notifyLinkedDeclarations(t.getId(), TypeNotification.TOURNEE_MODIFIEE,
                "La tournée " + t.getId() + " a été modifiée.");
        return TourneeMapper.toResponse(saved);
    }

    @Transactional
    public TourneeResponse start(String id) {
        Tournee t = findOrThrow(id);
        checkChefOwner(t);
        if (t.getStatut() != StatutTournee.PLANIFIEE) {
            throw new InvalidStateException("Seule une tournée PLANIFIEE peut démarrer.");
        }

        t.setStatut(StatutTournee.EN_COURS);
        Tournee saved = tourneeRepository.save(t);

        // [CHANGEMENT] Mise à jour typée via instanceof sur la sous-classe
        profilResponsableRepository.findByUtilisateurId(t.getChefEquipeId()).ifPresent(p -> {
            if (p instanceof ProfilChefEquipe chef) {
                chef.setTourneeEnCoursId(t.getId());
                profilResponsableRepository.save(chef);
            }
        });

        List<DeclarationCollecte> decls = declarationRepository.findByTourneeId(t.getId());
        for (DeclarationCollecte d : decls) {
            DeclarationService.appendStatus(d, StatutDeclaration.EN_COURS);
        }
        declarationRepository.saveAll(decls);

        if (t.getVergerConcerne() != null) {
            vergerRepository.findById(t.getVergerConcerne().getId()).ifPresent(v -> {
                v.setStatutRecolte(StatutRecolte.EN_RECOLTE);
                vergerRepository.save(v);
            });
        }
        return TourneeMapper.toResponse(saved);
    }

    public TourneeResponse updateAvancement(String id, Double quantiteRecolteeKg) {
        Tournee t = findOrThrow(id);
        checkChefOwner(t);
        if (t.getStatut() != StatutTournee.EN_COURS) {
            throw new InvalidStateException("L'avancement ne peut être mis à jour que si la tournée est EN_COURS.");
        }
        t.setQuantiteRecolteeKg(quantiteRecolteeKg);
        return TourneeMapper.toResponse(tourneeRepository.save(t));
    }

    @Transactional
    public TourneeResponse finish(String id) {
        Tournee t = findOrThrow(id);
        checkChefOwner(t);
        if (t.getStatut() != StatutTournee.EN_COURS) {
            throw new InvalidStateException("Seule une tournée EN_COURS peut être terminée.");
        }

        Instant now = Instant.now();
        t.setStatut(StatutTournee.TERMINEE);
        t.setDateFin(now);
        Tournee saved = tourneeRepository.save(t);

        releaseResources(t);

        // [CHANGEMENT] Libération de la tournée via instanceof sur la sous-classe
        profilResponsableRepository.findByUtilisateurId(t.getChefEquipeId()).ifPresent(p -> {
            if (p instanceof ProfilChefEquipe chef) {
                chef.setTourneeEnCoursId(null);
                profilResponsableRepository.save(chef);
            }
        });

        List<DeclarationCollecte> decls = declarationRepository.findByTourneeId(t.getId());
        for (DeclarationCollecte d : decls) {
            DeclarationService.appendStatus(d, StatutDeclaration.TERMINEE);
        }
        declarationRepository.saveAll(decls);

        if (t.getVergerConcerne() != null) {
            vergerRepository.findById(t.getVergerConcerne().getId()).ifPresent(v -> {
                v.setStatutRecolte(StatutRecolte.RECOLTE);
                if (v.getHistorique() == null) {
                    v.setHistorique(new ArrayList<>());
                }
                v.getHistorique().add(Verger.HistoriqueRecolte.builder()
                        .date(now)
                        .quantite(t.getQuantiteRecolteeKg() != null ? t.getQuantiteRecolteeKg() : 0.0)
                        .qualite(v.getRendementActuel() != null && v.getRendementActuel().getQualite() != null
                                ? v.getRendementActuel().getQualite().name() : "EXTRA")
                        .build());
                vergerRepository.save(v);
            });
        }
        return TourneeMapper.toResponse(saved);
    }

    @Transactional
    public TourneeResponse cancel(String id) {
        Tournee t = findOrThrow(id);
        if (t.getStatut() != StatutTournee.PLANIFIEE) {
            throw new InvalidStateException("Annulation autorisée uniquement si la tournée est PLANIFIEE.");
        }

        t.setStatut(StatutTournee.ANNULEE);
        Tournee saved = tourneeRepository.save(t);

        releaseResources(t);

        List<DeclarationCollecte> decls = declarationRepository.findByTourneeId(t.getId());
        for (DeclarationCollecte d : decls) {
            d.setTourneeId(null);
            DeclarationService.appendStatus(d, StatutDeclaration.VALIDEE);
            if (d.getAgriculteur() != null) {
                notificationService.notifyAgriculteur(
                        d.getAgriculteur().getId(),
                        TypeNotification.TOURNEE_ANNULEE,
                        "La tournée " + t.getId() + " a été annulée.",
                        "TOURNEE",
                        t.getId()
                );
            }
        }
        declarationRepository.saveAll(decls);
        return TourneeMapper.toResponse(saved);
    }

    private List<Ressource> validateAndLoadResources(List<String> ressourceIds, String ignoreTourneeId) {
        List<Ressource> ressources = new ArrayList<>();
        boolean hasBenne = false;
        boolean hasTracteur = false;

        for (String rId : ressourceIds) {
            Ressource r = ressourceRepository.findById(rId)
                    .orElseThrow(() -> new ResourceNotFoundException("Ressource introuvable: " + rId));
            if (r.getStatut() != StatutRessource.DISPONIBLE) {
                throw new ConflictException("Ressource non disponible: " + rId + " (" + r.getStatut() + ")");
            }
            if (ignoreTourneeId == null
                    && tourneeRepository.existsByRessourcesRessourceIdAndStatutIn(rId, ACTIVE_TOURNEE_STATUTS)) {
                throw new ConflictException("Ressource déjà affectée à une tournée active: " + rId);
            }
            if (r.getType() == TypeRessource.BENNE) {
                hasBenne = true;
            } else if (r.getType() == TypeRessource.TRACTEUR) {
                hasTracteur = true;
            }
            ressources.add(r);
        }

        if (!hasBenne || !hasTracteur) {
            throw new IllegalArgumentException("Une tournée requiert au moins 1 BENNE et 1 TRACTEUR.");
        }
        return ressources;
    }

    private void releaseResources(Tournee t) {
        if (t.getRessources() == null) {
            return;
        }
        List<String> ids = t.getRessources().stream().map(Tournee.RessourceSnapshot::getRessourceId).toList();
        List<Ressource> resources = ressourceRepository.findAllById(ids);
        resources.forEach(r -> r.setStatut(StatutRessource.DISPONIBLE));
        ressourceRepository.saveAll(resources);
    }

    private void linkDeclarations(List<String> declarationIds, String tourneeId, TypeNotification notifType, String msg) {
        if (declarationIds == null || declarationIds.isEmpty()) {
            return;
        }
        for (String dId : declarationIds) {
            DeclarationCollecte d = declarationRepository.findById(dId)
                    .orElseThrow(() -> new ResourceNotFoundException("Déclaration introuvable: " + dId));
            if (d.getStatutActuel() != StatutDeclaration.VALIDEE) {
                throw new InvalidStateException("Déclaration " + dId + " doit être VALIDEE (actuel: " + d.getStatutActuel() + ").");
            }
            d.setTourneeId(tourneeId);
            DeclarationService.appendStatus(d, StatutDeclaration.PLANIFIEE);
            declarationRepository.save(d);
            if (d.getAgriculteur() != null) {
                notificationService.notifyAgriculteur(d.getAgriculteur().getId(), notifType, msg, "TOURNEE", tourneeId);
            }
        }
    }

    private void notifyLinkedDeclarations(String tourneeId, TypeNotification type, String msg) {
        for (DeclarationCollecte d : declarationRepository.findByTourneeId(tourneeId)) {
            if (d.getAgriculteur() != null) {
                notificationService.notifyAgriculteur(d.getAgriculteur().getId(), type, msg, "TOURNEE", tourneeId);
            }
        }
    }

    private void checkChefOwner(Tournee t) {
        String userId = currentUserService.getCurrentUserId();
        if (!userId.equals(t.getChefEquipeId())) {
            throw new ForbiddenException("Vous n'êtes pas le chef d'équipe assigné à cette tournée.");
        }
    }

    private Tournee findOrThrow(String id) {
        return tourneeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tournée introuvable: " + id));
    }

    private Page<TourneeResponse> toPage(List<Tournee> all, int page, int size) {
        int start = Math.min(page * size, all.size());
        int end = Math.min(start + size, all.size());
        List<TourneeResponse> content = all.subList(start, end).stream().map(TourneeMapper::toResponse).toList();
        return new PageImpl<>(content, PageRequest.of(page, size), all.size());
    }

    private record SetZoneFilterHelper(VergerRepository vergerRepo, String zone) {
        boolean isInZone(Tournee t) {
            if (t.getVergerConcerne() == null) {
                return false;
            }
            return vergerRepo.findById(t.getVergerConcerne().getId())
                    .map(v -> zone.equals(v.getZone()))
                    .orElse(false);
        }
    }
}