package com.consultafacil.core.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Appointment times are local wall-clock values of the business (clients send them without offset),
 * so "now" and "today" must be read in the business zone, not in the server zone.
 */
@Configuration
public class BusinessClockConfig {

    @Bean
    public Clock businessClock(@Value("${app.business-timezone:America/Fortaleza}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }
}
