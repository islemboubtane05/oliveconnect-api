
package com.oliveconnect.platform.service;

import com.oliveconnect.platform.entity.ProfilResponsablePressoir;
import com.oliveconnect.platform.entity.Ressource;
import com.oliveconnect.platform.entity.Verger;
import com.oliveconnect.platform.entity.enums.*;
import com.oliveconnect.platform.repository.RessourceRepository;
import com.oliveconnect.platform.repository.VergerRepository;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExternalImportService {

    private final VergerRepository vergerRepository;
    private final RessourceRepository ressourceRepository;

    // MongoTemplate permet de rechercher directement une sous-classe concrète,
    // sans demander à Spring d'instancier la classe abstraite ProfilResponsable.
    private final MongoTemplate mongoTemplate;

    private final Validator validator;
    private final ObjectMapper objectMapper;

    @Value("${oliveconnect.import.scheduled:true}")
    private boolean scheduledEnabled;

    /**
     * Exécute automatiquement l'import selon l'intervalle configuré.
     * Par défaut, l'import est exécuté toutes les 5 minutes.
     */
    @Scheduled(fixedDelayString = "${oliveconnect.import.interval-ms:300000}")
    public void scheduledImport() {

        // Permet de désactiver l'import automatique depuis application.properties.
        if (!scheduledEnabled) {
            return;
        }

        importAll();
    }

    /**
     * Exécute les deux types d'import :
     * - Les données de référence : vergers et ressources.
     * - Les données dynamiques : maturité et capacité du pressoir.
     */
    public Map<String, Integer> importAll() {

        int refCount = loadReferentiels();
        int dynCount = loadDynamique();

        return Map.of(
                "referentielsImported", refCount,
                "dynamiqueUpdated", dynCount
        );
    }

    /**
     * Charge le fichier import/referentiels.json
     * puis applique les données dans MongoDB.
     */
    public int loadReferentiels() {

        try {
            ClassPathResource res =
                    new ClassPathResource("import/referentiels.json");

            if (!res.exists()) {
                return 0;
            }

            ReferentielsPayload payload = objectMapper.readValue(
                    res.getContentAsString(StandardCharsets.UTF_8),
                    ReferentielsPayload.class
            );

            return applyReferentiels(payload);

        } catch (Exception ex) {
            log.warn(
                    "Failed to read import/referentiels.json: {}",
                    ex.getMessage(),
                    ex
            );
            return 0;
        }
    }

    /**
     * Charge le fichier import/dynamique.json
     * puis applique les mises à jour dynamiques.
     */
    public int loadDynamique() {

        try {
            ClassPathResource res =
                    new ClassPathResource("import/dynamique.json");

            if (!res.exists()) {
                return 0;
            }

            DynamiquePayload payload = objectMapper.readValue(
                    res.getContentAsString(StandardCharsets.UTF_8),
                    DynamiquePayload.class
            );

            return applyDynamique(payload);

        } catch (Exception ex) {
            log.warn(
                    "Failed to read import/dynamique.json: {}",
                    ex.getMessage(),
                    ex
            );
            return 0;
        }
    }

    /**
     * Importe les vergers et les ressources externes.
     */
    public int applyReferentiels(ReferentielsPayload payload) {

        int imported = 0;

        // Import des vergers.
        if (payload.getVergers() != null) {

            for (VergerImportItem item : payload.getVergers()) {

                if (!isValid(item)) {
                    continue;
                }

                Verger verger = Verger.builder()
                        .id(item.getId())
                        .nom(item.getNom())
                        .zone(item.getZone())
                        .variete(item.getVariete())
                        .localisation(
                                new GeoJsonPoint(
                                        item.getLongitude(),
                                        item.getLatitude()
                                )
                        )
                        .agriculteurId(item.getAgriculteurId())
                        .statutRecolte(StatutRecolte.EN_PRODUCTION)
                        .build();

                vergerRepository.save(verger);
                imported++;
            }
        }

        // Import des ressources externes.
        if (payload.getRessources() != null) {

            for (RessourceImportItem item : payload.getRessources()) {

                if (!isValid(item)) {
                    continue;
                }

                // Une benne doit obligatoirement avoir une capacité positive.
                if (item.getType() == TypeRessource.BENNE
                        && (item.getCapacite() == null
                        || item.getCapacite() <= 0)) {

                    log.warn(
                            "Skipping invalid BENNE resource without positive capacity: {}",
                            item.getNom()
                    );

                    continue;
                }

                Ressource ressource = Ressource.builder()
                        .id(item.getId())
                        .type(item.getType())
                        .nom(item.getNom())
                        .capacite(item.getCapacite())
                        .statut(StatutRessource.DISPONIBLE)
                        .nomEntrepot(item.getNomEntrepot())
                        .build();

                ressourceRepository.save(ressource);
                imported++;
            }
        }

        return imported;
    }

    /**
     * Applique les mises à jour dynamiques :
     * - Mise à jour de la maturité des vergers.
     * - Mise à jour de la capacité disponible du pressoir.
     */
    public int applyDynamique(DynamiquePayload payload) {

        int updated = 0;

        // Mise à jour de la maturité des vergers.
        if (payload.getMaturites() != null) {

            for (MaturiteImportItem item : payload.getMaturites()) {

                if (!isValid(item)) {
                    continue;
                }

                vergerRepository.findById(item.getVergerId())
                        .ifPresent(v -> {

                            v.setDerniereMaturite(
                                    Verger.DerniereMaturite.builder()
                                            .indice(item.getIndice())
                                            .dateSignalement(Instant.now())
                                            .build()
                            );

                            // Un verger en production devient prêt à récolter
                            // lorsque son indice de maturité est optimal.
                            if (item.getIndice() == IndiceMaturite.OPTIMALE
                                    && v.getStatutRecolte()
                                    == StatutRecolte.EN_PRODUCTION) {

                                v.setStatutRecolte(
                                        StatutRecolte.PRET_A_RECOLTER
                                );
                            }

                            vergerRepository.save(v);
                        });

                updated++;
            }
        }

        // Mise à jour de la capacité disponible du pressoir.
        if (payload.getCapacitePressoir() != null
                && payload.getCapacitePressoir() >= 0) {

            // Recherche directe de la sous-classe concrète.
            // Cela évite l'instanciation de ProfilResponsable, qui est abstraite.
            Query query = new Query(
                    Criteria.where("typeResponsable")
                            .is(TypeResponsable.RESPONSABLE_PRESSOIR)
            );

            ProfilResponsablePressoir profil = mongoTemplate.findOne(
                    query,
                    ProfilResponsablePressoir.class,
                    "profils_responsables"
            );

            if (profil != null) {

                profil.setCapaciteDisponible(
                        payload.getCapacitePressoir()
                );

                // Sauvegarde dans la collection commune des profils responsables.
                mongoTemplate.save(
                        profil,
                        "profils_responsables"
                );

                updated++;

            } else {
                log.warn(
                        "No RESPONSABLE_PRESSOIR profile found for capacity update"
                );
            }
        }

        return updated;
    }

    /**
     * Vérifie les annotations de validation des données importées.
     * Les éléments invalides sont ignorés.
     */
    private <T> boolean isValid(T item) {

        Set<ConstraintViolation<T>> violations =
                validator.validate(item);

        if (!violations.isEmpty()) {

            log.warn(
                    "Skipping invalid import item {}: {}",
                    item.getClass().getSimpleName(),
                    violations
            );

            return false;
        }

        return true;
    }

    // =========================================================
    // DTO : STRUCTURE DU FICHIER referentiels.json
    // =========================================================

    @Data
    public static class ReferentielsPayload {

        private List<VergerImportItem> vergers;
        private List<RessourceImportItem> ressources;
    }

    @Data
    public static class VergerImportItem {

        private String id;

        @NotBlank
        private String nom;

        @NotBlank
        private String zone;

        @NotBlank
        private String variete;

        @NotNull
        private Double longitude;

        @NotNull
        private Double latitude;

        @NotBlank
        private String agriculteurId;
    }

    @Data
    public static class RessourceImportItem {

        private String id;

        @NotNull
        private TypeRessource type;

        @NotBlank
        private String nom;

        @Positive
        private Double capacite;

        private String nomEntrepot;
    }

    // =========================================================
    // DTO : STRUCTURE DU FICHIER dynamique.json
    // =========================================================

    @Data
    public static class DynamiquePayload {

        private List<MaturiteImportItem> maturites;
        private Double capacitePressoir;
    }

    @Data
    public static class MaturiteImportItem {

        @NotBlank
        private String vergerId;

        @NotNull
        private IndiceMaturite indice;
    }
}
