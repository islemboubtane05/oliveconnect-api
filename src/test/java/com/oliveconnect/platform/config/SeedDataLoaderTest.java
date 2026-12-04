package com.oliveconnect.platform.config;

import com.mongodb.client.MongoCollection;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SeedDataLoaderTest {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    void parseDocuments_utilisateurs_injectsRolesAndBcryptHash() throws Exception {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        SeedDataLoader loader = new SeedDataLoader(mongoTemplate, passwordEncoder);

        String json = new ClassPathResource("seed/utilisateurs.json")
                .getContentAsString(StandardCharsets.UTF_8);
        List<Document> docs = loader.parseDocuments("utilisateurs", json);

        assertEquals(6, docs.size());
        Document agri = docs.stream()
                .filter(d -> "USR_AGRI_01".equals(d.getString("_id")))
                .findFirst()
                .orElseThrow();
        assertEquals("AGRICULTEUR", agri.getString("role"));
        assertTrue(passwordEncoder.matches(SeedDataLoader.DEV_PASSWORD, agri.getString("motDePasseHash")));
    }

    @Test
    @SuppressWarnings("unchecked")
    void seedCollection_nonEmptyCollection_skipsInsert() throws Exception {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        MongoCollection<Document> collection = mock(MongoCollection.class);
        when(mongoTemplate.getCollection("vergers")).thenReturn(collection);
        when(collection.countDocuments()).thenReturn(2L);

        SeedDataLoader loader = new SeedDataLoader(mongoTemplate, passwordEncoder);
        loader.seedCollection("vergers");

        verify(collection, never()).insertMany(anyList());
    }
}
