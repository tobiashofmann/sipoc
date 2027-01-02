// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The fixed German headers and user text must reach the export as proper UTF-8. */
class ExportEncodingIntegrationTest extends ApiTestSupport {

    @Test
    void export_containsGermanHeadersAndUmlauts() throws Exception {
        String lipok = create("lipoks", Map.of("name", "Übergröße"));

        String markdown = text(HttpMethod.GET, "/api/lipoks/" + lipok + "/export", null);

        assertTrue(markdown.startsWith("# Übergröße\n"), markdown);
        assertTrue(markdown.contains("| änderer | datum | uhrzeit |"), markdown);
        assertTrue(markdown.contains("## Geschäftsobjekt\n\n| Geschäftsobjekt | Beschreibung |"), markdown);
    }
}
