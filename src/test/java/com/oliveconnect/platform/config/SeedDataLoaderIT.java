package com.oliveconnect.platform.config;

import com.oliveconnect.platform.repository.VergerRepository;
import com.oliveconnect.platform.support.MongoTestBase;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexInfo;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "spring.data.mongodb.auto-index-creation=true")
@ActiveProfiles("seed")
class SeedDataLoaderIT extends MongoTestBase {

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private VergerRepository vergerRepository;

    @Autowired
    private SeedDataLoader seedDataLoader;

    @BeforeEach
    void cleanDb() throws Exception {
        for (String name : mongoTemplate.getCollectionNames()) {
            mongoTemplate.getCollection(name).deleteMany(new Document());
        }
        seedDataLoader.run();
    }

    @Test
    void seed_populatesV1AndCreates2dsphereIndex() {
        assertTrue(vergerRepository.findById("V1").isPresent());
        List<IndexInfo> indexes = mongoTemplate.indexOps("vergers").getIndexInfo();
        assertFalse(indexes.isEmpty());
        assertTrue(indexes.stream().anyMatch(idx ->
                idx.getIndexFields().stream().anyMatch(f -> "localisation".equals(f.getKey()))));
    }
}
