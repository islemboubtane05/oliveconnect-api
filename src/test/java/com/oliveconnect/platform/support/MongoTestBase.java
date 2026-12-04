package com.oliveconnect.platform.support;

import com.mongodb.ConnectionString;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Value;

/**
 * Base class for Mongo-tagged integration tests.
 * Refuses to run against Atlas (mongodb.net) or any database other than oliveconnect_test.
 */
@Tag("mongo")
public abstract class MongoTestBase {

    public static final String EXPECTED_TEST_DB = "oliveconnect_test";

    @Value("${spring.mongodb.uri}")
    private String mongoUri;

    @BeforeEach
    void verifySafeTestDatabase() {
        assertSafeTestMongoUri(mongoUri);
    }

    public static void assertSafeTestMongoUri(String uri) {
        if (uri == null || uri.isBlank()) {
            throw new IllegalStateException("Test MongoDB URI must not be blank.");
        }
        String normalized = uri.toLowerCase();
        if (normalized.contains("mongodb.net")) {
            throw new IllegalStateException(
                    "Refusing to run tests against MongoDB Atlas (mongodb.net detected).");
        }
        ConnectionString connectionString = new ConnectionString(uri);
        String database = connectionString.getDatabase();
        if (!EXPECTED_TEST_DB.equals(database)) {
            throw new IllegalStateException(
                    "Refusing to run tests against database '" + database
                            + "'; expected '" + EXPECTED_TEST_DB + "'.");
        }
    }
}
