package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.request.DeclarationRequest;
import com.oliveconnect.platform.dto.request.UpdateDeclarationRequest;
import com.oliveconnect.platform.dto.response.DeclarationResponse;
import com.oliveconnect.platform.entity.DeclarationCollecte;
import com.oliveconnect.platform.entity.ProfilAgriculteur;
import com.oliveconnect.platform.entity.ProfilResponsable;
import com.oliveconnect.platform.entity.Tournee;
import com.oliveconnect.platform.entity.Verger;
import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutDeclaration;
import com.oliveconnect.platform.entity.enums.StatutTournee;
import com.oliveconnect.platform.entity.enums.TypeDeclaration;
import com.oliveconnect.platform.entity.enums.TypeNotification;
import com.oliveconnect.platform.exception.ForbiddenException;
import com.oliveconnect.platform.exception.InvalidStateException;
import com.oliveconnect.platform.exception.ResourceNotFoundException;
import com.oliveconnect.platform.mapper.DeclarationMapper;
import com.oliveconnect.platform.model.Utilisateur;
import com.oliveconnect.platform.repository.DeclarationCollecteRepository;
import com.oliveconnect.platform.repository.ProfilAgriculteurRepository;
import com.oliveconnect.platform.repository.TourneeRepository;
import com.oliveconnect.platform.repository.VergerRepository;
import com.oliveconnect.platform.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import com.oliveconnect.platform.entity.ProfilResponsableCollecte;
import com.oliveconnect.platform.entity.enums.TypeResponsable;
import com.oliveconnect.platform.repository.ProfilResponsableRepository;

@Service
@RequiredArgsConstructor
public class DeclarationService {

    private static final Set<StatutDeclaration> MODIFIABLE_STATUTS = Set.of(
            StatutDeclaration.SOUMISE,
            StatutDeclaration.VALIDEE,
            StatutDeclaration.PLANIFIEE
    );

    private final DeclarationCollecteRepository declarationRepository;
    private final VergerRepository vergerRepository;
    private final ProfilAgriculteurRepository profilAgriculteurRepository;
    private final ProfilResponsableRepository profilResponsableRepository;
    private final TourneeRepository tourneeRepository;
    private final CurrentUserService currentUserService;
    private final NotificationService notificationService;

    public DeclarationResponse create(DeclarationRequest request) {
        String userId = currentUserService.getCurrentUserId();
        ProfilAgriculteur profil = profilAgriculteurRepository.findByUtilisateurId(userId)
                .orElseThrow(() -> new ForbiddenException("Profil agriculteur introuvable."));

        Verger verger = vergerRepository.findById(request.getVergerId())
                .orElseThrow(() -> new ResourceNotFoundException("Verger introuvable: " + request.getVergerId()));

        if (!profil.getId().equals(verger.getAgriculteurId())) {
            throw new ForbiddenException("Ce verger ne vous appartient pas.");
        }

        List<DeclarationCollecte.HistoriqueStatut> history = new ArrayList<>();
        history.add(DeclarationCollecte.HistoriqueStatut.builder()
                .statut(StatutDeclaration.SOUMISE)
                .date(Instant.now())
                .build());

        DeclarationCollecte declaration = DeclarationCollecte.builder()
                .verger(DeclarationCollecte.VergerSnapshot.builder()
                        .id(verger.getId())
                        .nom(verger.getNom())
                        .zone(verger.getZone())
                        .build())
                .agriculteur(DeclarationCollecte.AgriculteurSnapshot.builder()
                        .id(profil.getId())
                        .numero(profil.getNumeroAdherent())
                        .build())
                .type(request.getType())
                .quantiteEstimee(request.getQuantiteEstimee())
                .datePrevue(request.getDatePrevue())
                .statutActuel(StatutDeclaration.SOUMISE)
                .historiqueStatuts(history)
                .build();

        DeclarationCollecte saved = declarationRepository.save(declaration);

        notificationService.notifyZoneResponsablesCollecte(
                verger.getZone(),
                TypeNotification.NOUVELLE_DECLARATION,
                "Nouvelle déclaration (" + saved.getType() + ") sur " + verger.getNom(),
                "DECLARATION",
                saved.getId()
        );

        return DeclarationMapper.toResponse(saved);
    }

    public Page<DeclarationResponse> listMine(StatutDeclaration statut, int page, int size) {
        String agriId = currentUserService.getAgriculteurId();
        List<DeclarationCollecte> list = declarationRepository.findByAgriculteurId(agriId).stream()
                .filter(d -> statut == null || d.getStatutActuel() == statut)
                .sorted(Comparator.comparing(this::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        return toPage(list, page, size);
    }

    public Page<DeclarationResponse> listForResponsable(
            StatutDeclaration statut,
            TypeDeclaration type,
            int page,
            int size
    ) {
        // Récupérer directement le profil concret du responsable de collecte.
        ProfilResponsableCollecte rc = profilResponsableRepository.findByUtilisateurIdAndTypeResponsable(
                        currentUserService.getCurrentUserId(),
                        TypeResponsable.RESPONSABLE_COLLECTE
                )
                .orElseThrow(() ->
                        new ForbiddenException("Profil responsable de collecte introuvable")
                );

        // Récupérer les déclarations de la zone du responsable.
        List<DeclarationCollecte> list = declarationRepository
                .findByVergerZone(rc.getZoneAffectee())
                .stream()
                .filter(d -> statut == null || d.getStatutActuel() == statut)
                .filter(d -> type == null || d.getType() == type)
                .sorted(
                        Comparator
                                .comparing(
                                        (DeclarationCollecte d) ->
                                                d.getType() == TypeDeclaration.URGENTE ? 0 : 1
                                )
                                .thenComparing(
                                        this::createdAt,
                                        Comparator.nullsLast(Comparator.naturalOrder())
                                )
                )
                .toList();

        return toPage(list, page, size);
    }

    public DeclarationResponse getById(String id) {
        DeclarationCollecte d = findOrThrow(id);
        Utilisateur current = currentUserService.getCurrentUtilisateur();
        if (current.getRole() == Role.ADMINISTRATEUR) {
            return DeclarationMapper.toResponse(d);
        }
        if (current.getRole() == Role.AGRICULTEUR) {
            String agriId = currentUserService.getAgriculteurId();
            if (d.getAgriculteur() == null || !agriId.equals(d.getAgriculteur().getId())) {
                throw new ForbiddenException("Accès refusé à cette déclaration.");
            }
            return DeclarationMapper.toResponse(d);
        }
        // [CHANGEMENT] Vérification du rôle principal RESPONSABLE (et plus RESPONSABLE_COLLECTE)
        if (current.getRole() == Role.RESPONSABLE) {
            ProfilResponsable rc = currentUserService.getResponsableProfile();
            if (d.getVerger() == null || !rc.getZoneAffectee().equals(d.getVerger().getZone())) {
                throw new ForbiddenException("Cette déclaration n'appartient pas à votre zone.");
            }
            return DeclarationMapper.toResponse(d);
        }
        throw new ForbiddenException("Accès refusé à cette déclaration.");
    }

    public DeclarationResponse update(String id, UpdateDeclarationRequest request) {
        DeclarationCollecte d = findOrThrow(id);
        checkFarmerOwner(d);
        checkModifiable(d);

        d.setType(request.getType());
        d.setQuantiteEstimee(request.getQuantiteEstimee());
        d.setDatePrevue(request.getDatePrevue());
        return DeclarationMapper.toResponse(declarationRepository.save(d));
    }

    public DeclarationResponse cancel(String id) {
        DeclarationCollecte d = findOrThrow(id);
        checkFarmerOwner(d);
        checkModifiable(d);

        appendStatus(d, StatutDeclaration.ANNULEE);
        return DeclarationMapper.toResponse(declarationRepository.save(d));
    }

    public DeclarationResponse validate(String id) {
        DeclarationCollecte d = findOrThrow(id);
        checkRcZone(d);
        if (d.getStatutActuel() != StatutDeclaration.SOUMISE) {
            throw new InvalidStateException("Seule une déclaration SOUMISE peut être validée (actuel: " + d.getStatutActuel() + ").");
        }
        appendStatus(d, StatutDeclaration.VALIDEE);
        DeclarationCollecte saved = declarationRepository.save(d);

        if (saved.getAgriculteur() != null) {
            notificationService.notifyAgriculteur(
                    saved.getAgriculteur().getId(),
                    TypeNotification.DECLARATION_VALIDEE,
                    "Votre déclaration sur " + saved.getVerger().getNom() + " a été validée.",
                    "DECLARATION",
                    saved.getId()
            );
        }
        return DeclarationMapper.toResponse(saved);
    }

    public DeclarationResponse reject(String id, String motif) {
        DeclarationCollecte d = findOrThrow(id);
        checkRcZone(d);
        if (d.getStatutActuel() != StatutDeclaration.SOUMISE) {
            throw new InvalidStateException("Seule une déclaration SOUMISE peut être rejetée (actuel: " + d.getStatutActuel() + ").");
        }
        appendStatus(d, StatutDeclaration.REJETEE);
        DeclarationCollecte saved = declarationRepository.save(d);

        if (saved.getAgriculteur() != null) {
            notificationService.notifyAgriculteur(
                    saved.getAgriculteur().getId(),
                    TypeNotification.DECLARATION_REJETEE,
                    "Votre déclaration sur " + saved.getVerger().getNom() + " a été rejetée: " + motif,
                    "DECLARATION",
                    saved.getId()
            );
        }
        return DeclarationMapper.toResponse(saved);
    }

    public static void appendStatus(DeclarationCollecte d, StatutDeclaration newStatut) {
        d.setStatutActuel(newStatut);
        if (d.getHistoriqueStatuts() == null) {
            d.setHistoriqueStatuts(new ArrayList<>());
        }
        d.getHistoriqueStatuts().add(DeclarationCollecte.HistoriqueStatut.builder()
                .statut(newStatut)
                .date(Instant.now())
                .build());
    }

    private DeclarationCollecte findOrThrow(String id) {
        return declarationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Déclaration introuvable: " + id));
    }

    private void checkFarmerOwner(DeclarationCollecte d) {
        String agriId = currentUserService.getAgriculteurId();
        if (d.getAgriculteur() == null || !agriId.equals(d.getAgriculteur().getId())) {
            throw new ForbiddenException("Vous n'êtes pas propriétaire de cette déclaration.");
        }
    }

    private void checkRcZone(DeclarationCollecte d) {
        // Récupérer le profil concret du responsable de collecte connecté.
        ProfilResponsableCollecte rc = profilResponsableRepository
                .findByUtilisateurIdAndTypeResponsable(
                        currentUserService.getCurrentUserId(),
                        TypeResponsable.RESPONSABLE_COLLECTE
                )
                .orElseThrow(() ->
                        new ForbiddenException("Profil responsable de collecte introuvable.")
                );

        // Vérifier que la déclaration appartient à la zone du responsable.
        if (d.getVerger() == null
                || !rc.getZoneAffectee().equals(d.getVerger().getZone())) {
            throw new ForbiddenException("Cette déclaration n'appartient pas à votre zone.");
        }
    }

    private void checkModifiable(DeclarationCollecte d) {
        if (!MODIFIABLE_STATUTS.contains(d.getStatutActuel())) {
            throw new InvalidStateException("Modification/annulation impossible au statut " + d.getStatutActuel());
        }
        if (d.getTourneeId() != null) {
            Tournee tournee = tourneeRepository.findById(d.getTourneeId()).orElse(null);
            if (tournee != null && tournee.getStatut() == StatutTournee.EN_COURS) {
                throw new InvalidStateException("Impossible: la tournée liée est déjà EN_COURS.");
            }
        }
    }

    private Instant createdAt(DeclarationCollecte d) {
        if (d.getHistoriqueStatuts() == null || d.getHistoriqueStatuts().isEmpty()) {
            return null;
        }
        return d.getHistoriqueStatuts().get(0).getDate();
    }

    private Page<DeclarationResponse> toPage(List<DeclarationCollecte> all, int page, int size) {
        int start = Math.min(page * size, all.size());
        int end = Math.min(start + size, all.size());
        List<DeclarationResponse> content = all.subList(start, end).stream()
                .map(DeclarationMapper::toResponse)
                .toList();
        return new PageImpl<>(content, PageRequest.of(page, size), all.size());
    }
}