package com.red404.dao;

import com.red404.config.DatabaseSchemaMigrator;
import com.red404.util.DBConnection;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import java.sql.Connection;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies donor registration account uniqueness rules:
 * - Phone number: strictly 1 account per mobile number
 * - Email address: up to 5 active accounts per email address
 */
public class DonorAccountLimitsTest {

    private static HikariDataSource testDs;
    private final DonorDao donorDao = new DonorDao();

    @BeforeAll
    static void setupDb() throws Exception {
        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl("jdbc:h2:mem:red404_limits_test;MODE=MySQL;DATABASE_TO_UPPER=FALSE;DB_CLOSE_DELAY=-1");
        cfg.setUsername("sa");
        cfg.setPassword("");
        cfg.setDriverClassName("org.h2.Driver");
        testDs = new HikariDataSource(cfg);

        new DBConnection().setDataSource(testDs);

        // Simulate legacy schema that still had UNIQUE on donors.email before migration
        try (Connection conn = testDs.getConnection(); Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS donors (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "donor_id VARCHAR(30) NULL DEFAULT NULL UNIQUE, " +
                    "name VARCHAR(150) NOT NULL, " +
                    "email VARCHAR(150) NOT NULL UNIQUE, " +
                    "phone VARCHAR(20) NOT NULL UNIQUE, " +
                    "password VARCHAR(255) NOT NULL, " +
                    "blood_type VARCHAR(20) NOT NULL, " +
                    "availability VARCHAR(40) DEFAULT 'Available'" +
                    ")");
        }

        ResourceDatabasePopulator pop = new ResourceDatabasePopulator();
        pop.addScript(new ClassPathResource("schema.sql"));
        pop.setContinueOnError(true);
        pop.execute(testDs);

        // Run DatabaseSchemaMigrator to drop legacy UNIQUE index on donors.email
        new DatabaseSchemaMigrator(testDs).run(null);
    }

    @AfterAll
    static void teardownDb() {
        if (testDs != null) {
            testDs.close();
        }
    }

    private Map<String, Object> buildDonor(String name, String email, String phone, String password) {
        Map<String, Object> d = new HashMap<>();
        d.put("name", name);
        d.put("email", email);
        d.put("phone", phone);
        d.put("password", password);
        d.put("bloodType", "O+");
        d.put("city", "Nainital");
        d.put("state", "Uttarakhand");
        d.put("pincode", "263136");
        return d;
    }

    @Test
    @DisplayName("1 phone -> max 1 account; same email -> up to 5 accounts allowed")
    void testPhoneUniqueAndEmailMaxFive() throws Exception {
        String sharedEmail = "shared.family@example.com";

        // Create 5 distinct donor accounts using the same email and 5 unique phone numbers
        for (int i = 1; i <= 5; i++) {
            String phone = "987654321" + i;
            assertFalse(donorDao.phoneExists(phone), "Phone should not exist yet: " + phone);
            assertEquals(i - 1, donorDao.countByEmail(sharedEmail));

            boolean inserted = donorDao.insert(buildDonor("Donor " + i, sharedEmail, phone, "StrongPass@123" + i));
            assertTrue(inserted, "Should insert donor #" + i + " with shared email");
            assertTrue(donorDao.phoneExists(phone), "Phone should exist after insert: " + phone);
        }

        // Duplicate phone check must block even with a different email
        assertTrue(donorDao.phoneExists("9876543211"));
        assertTrue(donorDao.phoneExists("+919876543211"));

        // Email count must be 5 (6th account blocked by controller check countByEmail >= 5)
        assertEquals(5, donorDao.countByEmail(sharedEmail));

        // Login by unique phone finds exact matching account
        Map<String, Object> third = donorDao.findByLogin("9876543213", "StrongPass@1233");
        assertNotNull(third);
        assertEquals("Donor 3", third.get("name"));

        // Login by shared email also resolves matching password row
        Map<String, Object> secondByEmail = donorDao.findByLogin(sharedEmail, "StrongPass@1232");
        assertNotNull(secondByEmail);
        assertEquals("Donor 2", secondByEmail.get("name"));
    }
}
