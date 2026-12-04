package com.oliveconnect.platform.config;

import com.oliveconnect.platform.entity.enums.Role;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.BsonArray;
import org.bson.BsonValue;
import org.bson.Document;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@Profile("seed")
@RequiredArgsConstructor
public class SeedDataLoader implements CommandLineRunner {

    public static final String DEV_PASSWORD = "Password123!";

    private static final List<String> COLLECTIONS = List.of(
            "utilisateurs",
            "profils_agriculteurs",
            "profils_responsables",
            "administrateurs",
            "vergers",
            "declarations_collecte",
            "ressources",
            "tournees",
            "receptions_pressoir",
            "kpis"
    );

    private static final Map<String, Role> SEED_USER_ROLES = Map.of(
            "USR_AGRI_01", Role.AGRICULTEUR,
            "USR_RC_01", Role.RESPONSABLE_COLLECTE,
            "USR_LOG_01", Role.RESPONSABLE_LOGISTIQUE,
            "USR_CE_01", Role.CHEF_EQUIPE,
            "USR_PRE_01", Role.RESPONSABLE_PRESSOIR,
            "USR_ADMIN_01", Role.ADMINISTRATEUR
    );

    private final MongoTemplate mongoTemplate;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        for (String collection : COLLECTIONS) {
            seedCollection(collection);
        }
    }

    public void seedCollection(String collectionName) throws Exception {
        var collection = mongoTemplate.getCollection(collectionName);
        if (collection.countDocuments() > 0) {
            log.info("Skipping seed for non-empty collection '{}'", collectionName);
            return;
        }

        ClassPathResource resource = new ClassPathResource("seed/" + collectionName + ".json");
        if (!resource.exists()) {
            log.warn("Seed file not found for collection '{}'", collectionName);
            return;
        }

        String json = resource.getContentAsString(StandardCharsets.UTF_8);
        List<Document> docs = parseDocuments(collectionName, json);
        if (!docs.isEmpty()) {
            collection.insertMany(docs);
            log.info("Seeded {} documents into '{}'", docs.size(), collectionName);
        }
    }

    List<Document> parseDocuments(String collectionName, String json) {
        BsonArray array = BsonArray.parse(json);
        List<Document> docs = new ArrayList<>(array.size());
        for (BsonValue value : array) {
            Document doc = Document.parse(value.asDocument().toJson());
            if ("utilisateurs".equals(collectionName)) {
                applyUtilisateurFixes(doc);
            }
            docs.add(doc);
        }
        return docs;
    }

    private void applyUtilisateurFixes(Document doc) {
        String id = doc.getString("_id");
        Role role = SEED_USER_ROLES.get(id);
        if (role != null) {
            doc.put("role", role.name());
        }
        doc.put("motDePasseHash", passwordEncoder.encode(DEV_PASSWORD));
    }
}
