// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.controller;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Attaching is idempotent: a second attach must not create a second row. */
class LipokDuplicateAttachIntegrationTest extends ApiTestSupport {

    @Test
    void attachTwice_keepsSingleEntryInEveryColumn() throws Exception {
        String lipok = create("lipoks", Map.of("name", "Idempotent"));
        String partner = create("business-partners", Map.of("name", "Partner"));
        Map<String, String> columns = Map.of(
                "suppliers", partner,
                "customers", partner,
                "inputs", create("inputs", Map.of("name", "Input", "type", "TEXT")),
                "outputs", create("outputs", Map.of("name", "Output", "type", "TEXT")),
                "process-steps", create("process-steps", Map.of("name", "Step")));

        for (var column : columns.entrySet()) {
            String path = "/api/lipoks/" + lipok + "/" + column.getKey() + "/" + column.getValue();
            post(path, null);
            post(path, null);
        }

        JsonNode detail = get("/api/lipoks/" + lipok);
        for (String field : List.of("suppliers", "customers", "inputs", "outputs", "processSteps")) {
            assertEquals(1, detail.get(field).size(), field);
        }
    }

    @Test
    void attachTwice_doesNotBreakReorder() throws Exception {
        String lipok = create("lipoks", Map.of("name", "Reorder"));
        String base = "/api/lipoks/" + lipok;
        String a = create("business-partners", Map.of("name", "A"));
        String b = create("business-partners", Map.of("name", "B"));
        post(base + "/suppliers/" + a, null);
        post(base + "/suppliers/" + b, null);
        post(base + "/suppliers/" + a, null);

        JsonNode suppliers = patch(base + "/suppliers/reorder", Map.of("orderedIds", List.of(b, a))).get("suppliers");

        assertEquals(b, suppliers.get(0).get("id").asText());
        assertEquals(a, suppliers.get(1).get("id").asText());
    }
}
