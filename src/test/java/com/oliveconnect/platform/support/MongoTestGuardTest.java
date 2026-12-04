package com.oliveconnect.platform.support;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MongoTestGuardTest {

    @Test
    void assertSafeTestMongoUri_localTestDb_succeeds() {
        assertDoesNotThrow(() -> MongoTestBase.assertSafeTestMongoUri(
                "mongodb://localhost:27018/oliveconnect_test?directConnection=true"));
    }

    @Test
    void assertSafeTestMongoUri_atlasUri_throwsIllegalState() {
        assertThrows(IllegalStateException.class, () -> MongoTestBase.assertSafeTestMongoUri(
                "mongodb+srv://user:pass@oliveconnect.mongodb.net/oliveconnect_test"));
    }

    @Test
    void assertSafeTestMongoUri_nonTestDatabase_throwsIllegalState() {
        assertThrows(IllegalStateException.class, () -> MongoTestBase.assertSafeTestMongoUri(
                "mongodb://localhost:27018/oliveconnect_db?directConnection=true"));
    }
}
