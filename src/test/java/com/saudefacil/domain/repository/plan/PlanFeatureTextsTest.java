package com.saudefacil.domain.repository.plan;

import com.saudefacil.SaudeFacilApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = SaudeFacilApplication.class)
@TestPropertySource(properties = {"spring.profiles.active=test"})
class PlanFeatureTextsTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void migratedPlansDoNotPromiseWhatTheProductDoesNotDeliver() {
        List<String> features = jdbcTemplate.queryForList(
                "SELECT features FROM plans WHERE id IN ('plan-free', 'plan-clinic')", String.class);

        assertThat(features).hasSize(2).allSatisfy(list -> assertThat(list)
                .doesNotContain("App mobile", "API de integração", "Gerente de conta dedicado"));
    }
}
