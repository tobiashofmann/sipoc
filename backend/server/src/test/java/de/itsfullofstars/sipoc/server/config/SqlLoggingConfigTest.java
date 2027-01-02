// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.Environment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Bound SQL parameters contain user data, so they may only be logged for the local h2 profile. */
class SqlLoggingConfigTest {

    private static final String BIND_LOG_LEVEL = "logging.level.org.hibernate.orm.jdbc.bind";
    private static final String SQL_LOG_LEVEL = "logging.level.org.hibernate.SQL";

    @ParameterizedTest
    @ValueSource(strings = {"mysql", "postgresql"})
    void persistentProfiles_doNotLogSql(String profile) {
        withProfile(profile, environment -> {
            assertNull(environment.getProperty(BIND_LOG_LEVEL));
            assertNull(environment.getProperty(SQL_LOG_LEVEL));
            assertNull(environment.getProperty("spring.jpa.show-sql"));
        });
    }

    @Test
    void h2Profile_logsSql() {
        withProfile("h2", environment -> assertEquals("TRACE", environment.getProperty(BIND_LOG_LEVEL)));
    }

    private void withProfile(String profile, java.util.function.Consumer<Environment> check) {
        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withPropertyValues("spring.profiles.active=" + profile)
                .run(context -> check.accept(context.getEnvironment()));
    }
}
