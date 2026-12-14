package com.hospital.booking;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "DB_URL=jdbc:h2:mem:hospital-migration-test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "DB_USERNAME=sa",
        "DB_PASSWORD=",
        "JWT_SECRET=VGhpc0lzQVRlc3RTZWNyZXRLZXlXaXRoTW9yZVRoYW5UaGlydHlUaHJlZUJ5dGVz",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true",
        "management.health.db.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class DepartmentMigrationIntegrationTest {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void migrationsCreateValidatedSchemaAndSeedDepartments() {
        Integer departmentCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM specializations", Integer.class);
        Integer medicalTableCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE UPPER(table_name) IN ('MEDICAL_RECORDS', 'PRESCRIPTIONS')",
                Integer.class);

        assertEquals(10, departmentCount);
        assertEquals(2, medicalTableCount);
    }
}
