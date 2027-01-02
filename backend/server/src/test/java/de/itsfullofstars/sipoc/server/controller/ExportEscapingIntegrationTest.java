// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** User text must not break the tables of the Markdown export. */
class ExportEscapingIntegrationTest extends ApiTestSupport {

    @Test
    void export_escapesTableCells() throws Exception {
        String lipok = create("lipoks", Map.of("name", "Escaping"));
        String supplier = create("business-partners", Map.of("name", "A|B"));
        String customer = create("business-partners", Map.of("name", "C\\D"));
        post("/api/lipoks/" + lipok + "/suppliers/" + supplier, null);
        post("/api/lipoks/" + lipok + "/customers/" + customer, null);
        post("/api/lipoks/" + lipok + "/gos", Map.of("name", "X|Y", "description", "Line 1\nLine 2\r\nLine 3"));

        String markdown = text(HttpMethod.GET, "/api/lipoks/" + lipok + "/export", null);

        assertTrue(markdown.contains("| A\\|B |  |  |  | C\\\\D |\n"), markdown);
        assertTrue(markdown.contains("| X\\|Y | Line 1<br>Line 2<br>Line 3 |\n"), markdown);
    }
}
