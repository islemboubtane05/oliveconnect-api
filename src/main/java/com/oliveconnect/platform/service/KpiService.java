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
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class KpiService {

    private final MongoTemplate mongoTemplate;
    private final KpiRepository kpiRepository;

    public List<KpiResponse> compute(String periode, TypeKPI type, String zone) {
        YearMonth ym = parsePeriode(periode);
        Instant start = ym.atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end = ym.plusMonths(1).atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<KpiResponse> results = new ArrayList<>();
        if (type == null || type == TypeKPI.RENDEMENT) {
            results.addAll(computeRendement(periode, zone));
        }
        if (type == null || type == TypeKPI.DELAI_COLLECTE) {
            results.addAll(computeDelaiCollecte(periode, zone, start, end));
        }
        if (type == null || type == TypeKPI.TAUX_REMPLISSAGE) {
            results.addAll(computeTauxRemplissage(periode, zone, start, end));
        }
        return results;
    }

    public List<KpiResponse> summary(String periode) {
        return compute(periode, null, null);
    }

    public List<KpiResponse> cacheComputed(String periode) {
        List<KpiResponse> computed = summary(periode);
        List<Kpi> entities = computed.stream()
                .map(k -> Kpi.builder()
                        .id("KPI_" + (k.getZone() != null ? k.getZone().replaceAll("\\s+", "_") : "ALL")
                                + "_" + k.getTypeKPI().name() + "_" + k.getPeriode())
                        .periode(k.getPeriode())
                        .typeKPI(k.getTypeKPI())
                        .zone(k.getZone())
                        .verger(k.getVerger())
                        .valeur(k.getValeur())
                        .unite(k.getUnite())
                        .build())
                .toList();
        kpiRepository.saveAll(entities);
        return computed;
    }

    private List<KpiResponse> computeRendement(String periode, String zone) {
        Criteria criteria = Criteria.where("rendementActuel.kgHa").ne(null);
        if (zone != null && !zone.isBlank()) {
            criteria = criteria.and("zone").is(zone);
        }
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(criteria),
                Aggregation.group("zone").avg("rendementActuel.kgHa").as("avgKgHa")
        );
        AggregationResults<Document> raw = mongoTemplate.aggregate(agg, Verger.class, Document.class);
        List<KpiResponse> list = new ArrayList<>();
        for (Document doc : raw.getMappedResults()) {
            String z = doc.getString("_id");
            Number val = doc.get("avgKgHa", Number.class);
            if (val != null) {
                list.add(KpiResponse.builder()
                        .id("KPI_" + sanitize(z) + "_RENDEMENT_" + periode)
                        .periode(periode)
                        .typeKPI(TypeKPI.RENDEMENT)
                        .zone(z)
                        .valeur(round2(val.doubleValue()))
                        .unite("kg/ha")
                        .build());
            }
        }
        return list;
    }

    private List<KpiResponse> computeDelaiCollecte(String periode, String zone, Instant start, Instant end) {
        List<Tournee> tournees = mongoTemplate.find(
                new Query(Criteria.where("dateDebut").gte(start).lt(end)),
                Tournee.class
        );
        if (tournees.isEmpty()) {
            return List.of();
        }

        Map<String, String> vergerZones = mongoTemplate.findAll(Verger.class).stream()
                .collect(Collectors.toMap(Verger::getId, Verger::getZone, (a, b) -> a));

        Map<String, List<Double>> delaysByZone = new java.util.LinkedHashMap<>();
        for (Tournee t : tournees) {
            if (t.getDateDebut() == null || t.getVergerConcerne() == null) {
                continue;
            }
            // Récupérer la zone réelle du verger associé à la tournée.
            String vZone = vergerZones.get(t.getVergerConcerne().getId());
            // Ignorer la tournée si sa zone est introuvable,
            // ou si elle ne correspond pas à la zone demandée.
            if (vZone == null || (zone != null && !zone.isBlank() && !zone.equals(vZone))) {
                continue;
            }
            List<DeclarationCollecte> decls = mongoTemplate.find(
                    new Query(Criteria.where("tourneeId").is(t.getId())),
                    DeclarationCollecte.class
            );
            for (DeclarationCollecte d : decls) {
                Instant soumise = findSoumiseDate(d);
                if (soumise != null) {
                    double days = (t.getDateDebut().toEpochMilli() - soumise.toEpochMilli()) / 86_400_000.0;
                    delaysByZone.computeIfAbsent(vZone, k -> new ArrayList<>()).add(Math.max(0.0, days));
                }
            }
        }

        return delaysByZone.entrySet().stream()
                .map(e -> {
                    double avg = e.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
                    return KpiResponse.builder()
                            .id("KPI_" + sanitize(e.getKey()) + "_DELAI_COLLECTE_" + periode)
                            .periode(periode)
                            .typeKPI(TypeKPI.DELAI_COLLECTE)
                            .zone(e.getKey())
                            .valeur(round2(avg))
                            .unite("jours")
                            .build();
                })
                .toList();
    }

    private List<KpiResponse> computeTauxRemplissage(String periode, String zone, Instant start, Instant end) {
        List<ReceptionPressoir> receptions = mongoTemplate.find(
                new Query(Criteria.where("dateReception").gte(start).lt(end)),
                ReceptionPressoir.class
        );
        if (receptions.isEmpty()) {
            return List.of();
        }

        Map<String, String> vergerZones = mongoTemplate.findAll(Verger.class).stream()
                .collect(Collectors.toMap(Verger::getId, Verger::getZone, (a, b) -> a));

        Map<String, double[]> totalsByZone = new java.util.LinkedHashMap<>();
        for (ReceptionPressoir rec : receptions) {
            if (rec.getTourneeId() == null || rec.getPoidsTotalKg() == null) {
                continue;
            }
            Tournee t = mongoTemplate.findById(rec.getTourneeId(), Tournee.class);
            if (t == null || t.getVergerConcerne() == null || t.getRessources() == null) {
                continue;
            }
            // Récupérer la zone réelle du verger associé à la tournée.
            // Ne pas utiliser "Sfax" comme valeur par défaut,
            // car cela pourrait attribuer une mauvaise zone au KPI.
            String vZone = vergerZones.get(t.getVergerConcerne().getId());
            // Ignorer la réception si la zone du verger est introuvable,
            // ou si elle ne correspond pas au filtre de zone sélectionné.
            if (vZone == null || vZone.isBlank()
                    || (zone != null && !zone.isBlank() && !zone.equals(vZone))) {
                continue;
            }
            double benneCap = t.getRessources().stream()
                    .filter(r -> r.getType() == TypeRessource.BENNE && r.getCapacite() != null)
                    .mapToDouble(Tournee.RessourceSnapshot::getCapacite)
                    .sum();
            if (benneCap > 0) {
                double[] acc = totalsByZone.computeIfAbsent(vZone, k -> new double[2]);
                acc[0] += rec.getPoidsTotalKg();
                acc[1] += benneCap;
            }
        }

        return totalsByZone.entrySet().stream()
                .map(e -> KpiResponse.builder()
                        .id("KPI_" + sanitize(e.getKey()) + "_TAUX_REMPLISSAGE_" + periode)
                        .periode(periode)
                        .typeKPI(TypeKPI.TAUX_REMPLISSAGE)
                        .zone(e.getKey())
                        .valeur(round2((e.getValue()[0] / e.getValue()[1]) * 100.0))
                        .unite("%")
                        .build())
                .toList();
    }

    private Instant findSoumiseDate(DeclarationCollecte d) {
        if (d.getHistoriqueStatuts() == null) {
            return null;
        }
        return d.getHistoriqueStatuts().stream()
                .filter(h -> h.getStatut() == StatutDeclaration.SOUMISE)
                .map(DeclarationCollecte.HistoriqueStatut::getDate)
                .findFirst()
                .orElse(null);
    }

    private YearMonth parsePeriode(String periode) {
        try {
            return YearMonth.parse(periode);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Format de période invalide (attendu YYYY-MM): " + periode);
        }
    }

    private String sanitize(String zone) {
        return zone == null ? "ALL" : zone.replaceAll("\\s+", "_");
    }

    private double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
