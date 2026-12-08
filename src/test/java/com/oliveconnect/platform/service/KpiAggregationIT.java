package com.oliveconnect.platform.service;

import com.oliveconnect.platform.config.SeedDataLoader;
import com.oliveconnect.platform.dto.response.KpiResponse;
import com.oliveconnect.platform.entity.enums.TypeKPI;
import com.oliveconnect.platform.support.MongoTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("seed")
class KpiAggregationIT extends MongoTestBase {

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private SeedDataLoader seedDataLoader;

    @Autowired
    private KpiService kpiService;

    @BeforeEach
    void setupSeed() throws Exception {
        // Réinitialiser la base de test avant chaque test.
        mongoTemplate.getDb().drop();
        seedDataLoader.run();
    }

    @Test
    void compute_seedData202311_returnsRendement850_5ForSfaxNord() {

        List<KpiResponse> list = kpiService.compute(
                "2023-11",
                TypeKPI.RENDEMENT,
                "Sfax Nord"
        );

        assertEquals(1, list.size());
        assertEquals(850.5, list.get(0).getValeur(), 0.01);
        assertEquals(TypeKPI.RENDEMENT, list.get(0).getTypeKPI());
        assertEquals("Sfax Nord", list.get(0).getZone());
    }

    @Test
    void compute_noReceptionInPeriod_returnsNoTauxRemplissageKpis() {

        List<KpiResponse> list = kpiService.compute(
                "2099-01",
                TypeKPI.TAUX_REMPLISSAGE,
                null
        );

        assertTrue(list.isEmpty());
    }
}