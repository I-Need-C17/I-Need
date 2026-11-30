package it.unisa.ineed;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Test tecnico di integrazione con PostgreSQL 15, abilitato quando INEED_DB_TESTS=true.
 */
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
@EnabledIfEnvironmentVariable(named = "INEED_DB_TESTS", matches = "true")
class DatabaseIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void databaseConnectionIsHealthy() {
        Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        assertThat(result).isEqualTo(1);
    }
}
