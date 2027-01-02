// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.controller;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Updating custom properties replaces the whole set, including when keys are kept. */
class GoCustomPropertyIntegrationTest extends ApiTestSupport {

    @Test
    void patch_keepsUpdatesAddsAndRemovesKeys() throws Exception {
        String go = create("gos", Map.of("name", "Props", "customProperties",
                List.of(property("kept", "same"), property("changed", "old"), property("removed", "x"))));

        patch("/api/gos/" + go, Map.of("customProperties",
                List.of(property("kept", "same"), property("changed", "new"), property("added", "y"))));

        assertEquals(Map.of("kept", "same", "changed", "new", "added", "y"), propertiesOf(go));
    }

    @Test
    void patch_renamesGoWithUnchangedProperties() throws Exception {
        String go = create("gos", Map.of("name", "Before", "customProperties", List.of(property("a", "1"))));

        JsonNode updated = patch("/api/gos/" + go, Map.of("name", "After", "customProperties", List.of(property("a", "1"))));

        assertEquals("After", updated.get("name").asText());
        assertEquals(Map.of("a", "1"), propertiesOf(go));
    }

    @Test
    void patch_withEmptyList_removesAll() throws Exception {
        String go = create("gos", Map.of("name", "Empty", "customProperties", List.of(property("a", "1"))));

        patch("/api/gos/" + go, Map.of("customProperties", List.of()));

        assertEquals(Map.of(), propertiesOf(go));
    }

    @Test
    void patch_withDuplicateKeys_isRejected() throws Exception {
        String go = create("gos", Map.of("name", "Duplicate", "customProperties", List.of(property("a", "1"))));

        send(HttpMethod.PATCH, "/api/gos/" + go, Map.of("customProperties", List.of(property("a", "2"), property("a", "3"))))
                .andExpect(status().isBadRequest());

        assertEquals(Map.of("a", "1"), propertiesOf(go));
    }

    private Map<String, String> property(String key, String value) {
        return Map.of("key", key, "value", value);
    }

    private Map<String, String> propertiesOf(String goId) throws Exception {
        Map<String, String> result = new HashMap<>();
        for (JsonNode p : get("/api/gos/" + goId).get("customProperties")) {
            result.put(p.get("key").asText(), p.get("value").asText());
        }
        return result;
    }
}
