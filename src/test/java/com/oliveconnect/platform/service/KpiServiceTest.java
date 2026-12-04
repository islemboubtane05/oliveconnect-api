package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.response.KpiResponse;
import com.oliveconnect.platform.entity.Verger;
import com.oliveconnect.platform.entity.enums.TypeKPI;
import com.oliveconnect.platform.repository.KpiRepository;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Query;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class KpiServiceTest {

    private final MongoTemplate mongoTemplate = mock(MongoTemplate.class);
    private final KpiRepository kpiRepository = mock(KpiRepository.class);
    private final KpiService kpiService = new KpiService(mongoTemplate, kpiRepository);

    @Test
    @SuppressWarnings("unchecked")
    void compute_rendement_returnsZoneAverage() {
        AggregationResults<Document> results = new AggregationResults<>(
                List.of(new Document("_id", "Sfax Nord").append("avgKgHa", 850.5)),
                new Document()
        );
        when(mongoTemplate.aggregate(any(Aggregation.class), eq(Verger.class), eq(Document.class)))
                .thenReturn(results);

        List<KpiResponse> list = kpiService.compute("2023-11", TypeKPI.RENDEMENT, "Sfax Nord");
        assertEquals(1, list.size());
        assertEquals(850.5, list.get(0).getValeur());
        assertEquals("kg/ha", list.get(0).getUnite());
    }

    @Test
    void compute_emptyPeriod_returnsEmptyList() {
        when(mongoTemplate.find(any(Query.class), any())).thenReturn(List.of());
        List<KpiResponse> list = kpiService.compute("2099-01", TypeKPI.DELAI_COLLECTE, null);
        assertTrue(list.isEmpty());
    }
}
