// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.controller;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** null means "unchanged" on PATCH, so clearing optional Go fields needs clearFields. */
class GoClearFieldsIntegrationTest extends ApiTestSupport {

    @Test
    void clearFields_resetsParentAndEnums() throws Exception {
        String parent = create("gos", Map.of("name", "Parent"));
        String go = createFullGo(parent);

        patch("/api/gos/" + go, Map.of("clearFields", List.of("parentId", "type", "importance", "criticality")));

        JsonNode detail = get("/api/gos/" + go);
        for (String field : List.of("parentId", "type", "importance", "criticality")) {
            assertTrue(detail.get(field).isNull(), field);
        }
    }

    @Test
    void patch_withoutClearFields_keepsValues() throws Exception {
        String parent = create("gos", Map.of("name", "Parent"));
        String go = createFullGo(parent);

        JsonNode updated = patch("/api/gos/" + go, Map.of("name", "Renamed", "description", ""));

        assertEquals(parent, updated.get("parentId").asText());
        assertEquals("PHYSICAL", updated.get("type").asText());
        assertEquals("", updated.get("description").asText());
    }

    @Test
    void clearFields_rejectsOtherFields() throws Exception {
        String go = create("gos", Map.of("name", "Keep"));

        send(HttpMethod.PATCH, "/api/gos/" + go, Map.of("clearFields", List.of("name"))).andExpect(status().isBadRequest());

        assertEquals("Keep", get("/api/gos/" + go).get("name").asText());
    }

    private String createFullGo(String parentId) throws Exception {
        return create("gos", Map.of("name", "Full", "description", "Text", "parentId", parentId,
                "type", "PHYSICAL", "importance", "HIGH", "criticality", "INTERNAL"));
    }
}
