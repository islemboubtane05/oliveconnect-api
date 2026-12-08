
package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.response.KpiResponse;
import com.oliveconnect.platform.entity.DeclarationCollecte;
import com.oliveconnect.platform.entity.Kpi;
import com.oliveconnect.platform.entity.ReceptionPressoir;
import com.oliveconnect.platform.entity.Tournee;
import com.oliveconnect.platform.entity.Verger;
import com.oliveconnect.platform.entity.enums.StatutDeclaration;
import com.oliveconnect.platform.entity.enums.TypeKPI;
import com.oliveconnect.platform.entity.enums.TypeRessource;
import com.oliveconnect.platform.repository.KpiRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class KpiService {

    private final MongoTemplate mongoTemplate;
    private final KpiRepository kpiRepository;

    /**
     * Calcule les trois types de KPI, sauvegarde les résultats
     * et retourne les données pour leur affichage dans Angular.
     */
    public List<KpiResponse> compute(String periode, TypeKPI type, String zone) {

        YearMonth ym = parsePeriode(periode);

        Instant start = ym.atDay(1)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        Instant end = ym.plusMonths(1)
                .atDay(1)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        List<KpiResponse> computed = new ArrayList<>();

        // Calculer systématiquement les trois types de KPI.
        computed.addAll(computeRendement(periode, null));
        computed.addAll(computeDelaiCollecte(periode, null, start, end));
        computed.addAll(computeTauxRemplissage(periode, null, start, end));

        // Sauvegarder tous les KPI calculés dans MongoDB.
        saveComputedKpis(computed);

        // Appliquer les filtres uniquement après le calcul et la sauvegarde.
        return mergeWithStoredKpis(computed, periode, type, zone);
    }
    /**
     * Retourne les trois types de KPI d'une période.
     */
    public List<KpiResponse> summary(String periode) {
        return compute(periode, null, null);
    }

    /**
     * Calcule et sauvegarde les KPI d'une période.
     * La méthode compute effectue déjà la sauvegarde.
     */
    public List<KpiResponse> cacheComputed(String periode) {
        return summary(periode);
    }

    /**
     * Calcule le rendement de chaque verger.
     *
     * Source : collection vergers.
     * Champ : rendementActuel.kgHa.
     */
    private List<KpiResponse> computeRendement(String periode, String zone) {

        List<Verger> vergers = mongoTemplate.findAll(Verger.class);

        List<KpiResponse> results = new ArrayList<>();

        for (Verger verger : vergers) {

            if (verger.getRendementActuel() == null
                    || verger.getRendementActuel().getKgHa() == null) {
                continue;
            }

            // FIX: un verger sans _id ne peut pas produire de KPI stockable
            // (saveComputedKpis l'ignorerait silencieusement). On l'écarte ici.
            if (verger.getId() == null) {
                continue;
            }

            // Appliquer le filtre de zone.
            if (!matchesZone(verger.getZone(), zone)) {
                continue;
            }
            // ... reste inchangé

            results.add(KpiResponse.builder()
                    .id(buildKpiId(verger.getId(), TypeKPI.RENDEMENT, periode))
                    .periode(periode)
                    .typeKPI(TypeKPI.RENDEMENT)
                    .verger(toVergerRef(verger))
                    .zone(verger.getZone())
                    .valeur(round2(verger.getRendementActuel().getKgHa()))
                    .unite("kg/ha")
                    .build());
        }

        return results;
    }

    /**
     * Calcule le délai moyen de collecte par verger.
     *
     * Le délai est calculé entre :
     * - la date de soumission de la déclaration (SOUMISE) ;
     * - la date de début de la tournée associée.
     *
     * Sources : tournees, declarations_collecte et vergers.
     */
    private List<KpiResponse> computeDelaiCollecte(
            String periode,
            String zone,
            Instant start,
            Instant end) {

        List<Tournee> tournees = mongoTemplate.find(
                new Query(Criteria.where("dateDebut").gte(start).lt(end)),
                Tournee.class
        );

        Map<String, Verger> vergersParId = getVergersParId();

        // Regrouper les délais par identifiant de verger.
        Map<String, List<Double>> delaisParVerger = new LinkedHashMap<>();

        for (Tournee tournee : tournees) {

            if (tournee.getDateDebut() == null
                    || tournee.getVergerConcerne() == null
                    || tournee.getVergerConcerne().getId() == null) {
                continue;
            }

            String vergerId = tournee.getVergerConcerne().getId();

            Verger verger = vergersParId.get(vergerId);

            if (verger == null) {
                continue;
            }

            // Appliquer le filtre de zone.
            if (!matchesZone(verger.getZone(), zone)) {
                continue;
            }

            // Récupérer les déclarations associées à cette tournée.
            List<DeclarationCollecte> declarations = mongoTemplate.find(
                    new Query(Criteria.where("tourneeId").is(tournee.getId())),
                    DeclarationCollecte.class
            );

            for (DeclarationCollecte declaration : declarations) {

                Instant dateSoumission = findSoumiseDate(declaration);

                if (dateSoumission == null) {
                    continue;
                }

                // Calculer le délai en jours.
                double delaiJours =
                        (tournee.getDateDebut().toEpochMilli()
                                - dateSoumission.toEpochMilli())
                                / 86_400_000.0;

                // Ignorer les délais négatifs.
                if (delaiJours < 0) {
                    continue;
                }

                delaisParVerger
                        .computeIfAbsent(vergerId, k -> new ArrayList<>())
                        .add(delaiJours);
            }
        }

        List<KpiResponse> results = new ArrayList<>();

        // Calculer la moyenne des délais pour chaque verger.
        for (Map.Entry<String, List<Double>> entry : delaisParVerger.entrySet()) {

            Verger verger = vergersParId.get(entry.getKey());

            double moyenne = entry.getValue()
                    .stream()
                    .mapToDouble(Double::doubleValue)
                    .average()
                    .orElse(0.0);

            results.add(KpiResponse.builder()
                    .id(buildKpiId(verger.getId(), TypeKPI.DELAI_COLLECTE, periode))
                    .periode(periode)
                    .typeKPI(TypeKPI.DELAI_COLLECTE)
                    .verger(toVergerRef(verger))
                    .zone(verger.getZone())
                    .valeur(round2(moyenne))
                    .unite("jours")
                    .build());
        }

        return results;
    }

    /**
     * Calcule le taux de remplissage des bennes par verger.
     *
     * Formule :
     * (Poids total réceptionné / Capacité totale des bennes) * 100.
     *
     * Sources : receptions_pressoir, tournees et vergers.
     */
    private List<KpiResponse> computeTauxRemplissage(
            String periode,
            String zone,
            Instant start,
            Instant end) {

        List<ReceptionPressoir> receptions = mongoTemplate.find(
                new Query(Criteria.where("dateReception").gte(start).lt(end)),
                ReceptionPressoir.class
        );

        Map<String, Verger> vergersParId = getVergersParId();

        // Stocker le poids réceptionné et la capacité par verger.
        Map<String, double[]> totauxParVerger = new LinkedHashMap<>();

        for (ReceptionPressoir reception : receptions) {

            if (reception.getTourneeId() == null
                    || reception.getPoidsTotalKg() == null) {
                continue;
            }

            // Retrouver la tournée à partir de son identifiant.
            Tournee tournee = mongoTemplate.findById(
                    reception.getTourneeId(),
                    Tournee.class
            );

            if (tournee == null
                    || tournee.getVergerConcerne() == null
                    || tournee.getVergerConcerne().getId() == null
                    || tournee.getRessources() == null) {
                continue;
            }

            String vergerId = tournee.getVergerConcerne().getId();

            Verger verger = vergersParId.get(vergerId);

            if (verger == null) {
                continue;
            }

            // Appliquer le filtre de zone.
            if (!matchesZone(verger.getZone(), zone)) {
                continue;
            }

            // Additionner les capacités des bennes affectées à la tournée.
            double capaciteBennes = tournee.getRessources()
                    .stream()
                    .filter(r -> r.getType() == TypeRessource.BENNE
                            && r.getCapacite() != null
                            && r.getCapacite() > 0)
                    .mapToDouble(Tournee.RessourceSnapshot::getCapacite)
                    .sum();

            if (capaciteBennes <= 0) {
                continue;
            }

            double[] totaux = totauxParVerger.computeIfAbsent(
                    vergerId,
                    k -> new double[2]
            );

            // Index 0 : poids total réceptionné.
            // Index 1 : capacité totale des bennes.
            totaux[0] += reception.getPoidsTotalKg();
            totaux[1] += capaciteBennes;
        }

        List<KpiResponse> results = new ArrayList<>();

        // Calculer le taux de remplissage de chaque verger.
        for (Map.Entry<String, double[]> entry : totauxParVerger.entrySet()) {

            Verger verger = vergersParId.get(entry.getKey());

            double poidsTotal = entry.getValue()[0];
            double capaciteTotale = entry.getValue()[1];

            if (capaciteTotale <= 0) {
                continue;
            }

            double taux = (poidsTotal / capaciteTotale) * 100.0;

            results.add(KpiResponse.builder()
                    .id(buildKpiId(verger.getId(), TypeKPI.TAUX_REMPLISSAGE, periode))
                    .periode(periode)
                    .typeKPI(TypeKPI.TAUX_REMPLISSAGE)
                    .verger(toVergerRef(verger))
                    .zone(verger.getZone())
                    .valeur(round2(taux))
                    .unite("%")
                    .build());
        }

        return results;
    }

    /**
     * Récupère les vergers et les indexe par leur identifiant MongoDB.
     */
    private Map<String, Verger> getVergersParId() {

        Map<String, Verger> result = new LinkedHashMap<>();

        for (Verger verger : mongoTemplate.findAll(Verger.class)) {
            if (verger.getId() != null) {
                result.put(verger.getId(), verger);
            }
        }

        return result;
    }

    /**
     * Construit la référence du verger enregistrée dans le document KPI.
     */
    private Kpi.VergerRef toVergerRef(Verger verger) {

        return Kpi.VergerRef.builder()
                .id(verger.getId())
                .nom(verger.getNom())
                .build();
    }

    /**
     * Recherche la date de première soumission d'une déclaration.
     */
    private Instant findSoumiseDate(DeclarationCollecte declaration) {

        if (declaration.getHistoriqueStatuts() == null) {
            return null;
        }

        return declaration.getHistoriqueStatuts()
                .stream()
                .filter(h -> h.getStatut() == StatutDeclaration.SOUMISE)
                .map(DeclarationCollecte.HistoriqueStatut::getDate)
                .filter(date -> date != null)
                .findFirst()
                .orElse(null);
    }

    /**
     * Vérifie si la zone correspond au filtre demandé.
     * Exemple : "Sfax" correspond à "Sfax Nord".
     */
    private boolean matchesZone(String vergerZone, String zoneFilter) {

        if (zoneFilter == null || zoneFilter.isBlank()) {
            return true;
        }

        if (vergerZone == null || vergerZone.isBlank()) {
            return false;
        }

        return vergerZone.trim()
                .toLowerCase(java.util.Locale.ROOT)
                .contains(zoneFilter.trim().toLowerCase(java.util.Locale.ROOT));
    }


    /**
     * Enregistre les KPI calculés ou met à jour les documents existants.
     * Utilise explicitement la collection MongoDB "kpis".
     */
    private void saveComputedKpis(List<KpiResponse> computed) {

        for (KpiResponse response : computed) {

            if (response.getVerger() == null
                    || response.getVerger().getId() == null) {
                continue;
            }

            Criteria criteria = Criteria.where("periode")
                    .is(response.getPeriode())
                    .and("typeKPI")
                    .is(response.getTypeKPI())
                    .and("verger.id")
                    .is(response.getVerger().getId());

            Query query = new Query(criteria);

            // Rechercher le document existant dans la collection kpis.
            Kpi existing = mongoTemplate.findOne(query, Kpi.class, "kpis");

            String id = existing != null
                    ? existing.getId()
                    : response.getId();

            Kpi entity = Kpi.builder()
                    .id(id)
                    .periode(response.getPeriode())
                    .typeKPI(response.getTypeKPI())
                    .verger(response.getVerger())
                    .zone(response.getZone())
                    .valeur(response.getValeur())
                    .unite(response.getUnite())
                    .build();

            // Insérer ou mettre à jour dans la collection kpis.
            mongoTemplate.save(entity, "kpis");
        }
    }



    /**
     * Complète les résultats calculés avec les KPI déjà enregistrés.
     * Les résultats recalculés restent prioritaires.
     */
    private List<KpiResponse> mergeWithStoredKpis(
            List<KpiResponse> computed,
            String periode,
            TypeKPI type,
            String zone) {

        Map<String, KpiResponse> results = new LinkedHashMap<>();

        // Ajouter les résultats fraîchement calculés.
        for (KpiResponse response : computed) {

            if (response.getVerger() == null
                    || response.getVerger().getId() == null) {
                continue;
            }
            // Appliquer le filtre du type après le calcul.
            if (type != null && response.getTypeKPI() != type) {
                continue;
            }
            // Appliquer le filtre de zone après le calcul.
            if (!matchesZone(response.getZone(), zone)) {
                continue;
            }
            String key = response.getTypeKPI()
                    + "_" + response.getVerger().getId();

            results.put(key, response);
        }

        // Lire explicitement les KPI dans la collection MongoDB "kpis".
        Query query = new Query(Criteria.where("periode").is(periode));

        List<Kpi> stored = mongoTemplate.find(query, Kpi.class, "kpis");

        for (Kpi kpi : stored) {

            if (kpi.getTypeKPI() == null
                    || kpi.getVerger() == null
                    || kpi.getVerger().getId() == null) {
                continue;
            }

            // Respecter le filtre du type.
            if (type != null && kpi.getTypeKPI() != type) {
                continue;
            }

            // Respecter le filtre de zone.
            if (!matchesZone(kpi.getZone(), zone)) {
                continue;
            }

            String key = kpi.getTypeKPI()
                    + "_" + kpi.getVerger().getId();

            // Conserver les résultats recalculés en priorité.
            results.putIfAbsent(key, KpiResponse.builder()
                    .id(kpi.getId())
                    .periode(kpi.getPeriode())
                    .typeKPI(kpi.getTypeKPI())
                    .verger(kpi.getVerger())
                    .zone(kpi.getZone())
                    .valeur(kpi.getValeur())
                    .unite(kpi.getUnite())
                    .build());
        }

        return new ArrayList<>(results.values());
    }


    /**
     * Génère un identifiant déterministe pour un KPI.
     */
    private String buildKpiId(String vergerId, TypeKPI type, String periode) {

        return "KPI_" + sanitize(vergerId)
                + "_" + type.name()
                + "_" + periode;
    }

    /**
     * Nettoie les identifiants utilisés dans les noms des KPI.
     */
    private String sanitize(String value) {

        return value == null
                ? "ALL"
                : value.replaceAll("[^a-zA-Z0-9_-]", "_");
    }

    /**
     * Vérifie et convertit la période au format AAAA-MM.
     */
    private YearMonth parsePeriode(String periode) {

        try {
            return YearMonth.parse(periode);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "La période doit respecter le format AAAA-MM : " + periode,
                    e
            );
        }
    }

    /**
     * Arrondit une valeur à deux chiffres après la virgule.
     */
    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
