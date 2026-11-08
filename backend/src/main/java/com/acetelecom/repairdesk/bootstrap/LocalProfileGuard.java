package com.acetelecom.repairdesk.bootstrap;

import java.util.Arrays;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;

/**
 * Stops the local-test profile before Flyway runs if it would touch another database.
 * Tests and the prod profile are left alone.
 */
public class LocalProfileGuard implements EnvironmentPostProcessor, Ordered {

    static final String PROFILE = "local-test";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (!has(environment, PROFILE) || has(environment, "test")) {
            return;
        }
        if (has(environment, "prod")) {
            throw new IllegalStateException("The local-test profile cannot run together with prod.");
        }
        LocalDatabaseGuard.requireLocalDatabase(environment.getProperty("spring.datasource.url"));
    }

    @Override
    public int getOrder() {
        // After Spring Boot has loaded application-local-test.yml.
        return Ordered.HIGHEST_PRECEDENCE + 15;
    }

    private static boolean has(ConfigurableEnvironment environment, String profile) {
        if (Arrays.asList(environment.getActiveProfiles()).contains(profile)) {
            return true;
        }
        String configured = environment.getProperty("spring.profiles.active");
        if (configured == null) {
            return false;
        }
        for (String part : configured.split(",")) {
            if (profile.equals(part.trim())) {
                return true;
            }
        }
        return false;
    }
}
