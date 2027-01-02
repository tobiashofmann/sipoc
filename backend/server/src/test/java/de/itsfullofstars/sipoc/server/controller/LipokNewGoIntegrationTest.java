// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.controller;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Creating a Go directly on a Lipok must store everything in the GoCreateDto. */
class LipokNewGoIntegrationTest extends ApiTestSupport {

    @Test
    void createGoOnLipok_keepsCustomProperties() throws Exception {
        String lipok = create("lipoks", Map.of("name", "Lipok"));

        JsonNode gos = post("/api/lipoks/" + lipok + "/gos",
                Map.of("name", "New Go", "customProperties", List.of(Map.of("key", "owner", "value", "IT")))).get("gos");

        JsonNode properties = get("/api/gos/" + gos.get(0).get("id").asText()).get("customProperties");
        assertEquals(1, properties.size());
        assertEquals("owner", properties.get(0).get("key").asText());
        assertEquals("IT", properties.get(0).get("value").asText());
    }

    @Test
    void createGoOnLipok_rejectsDuplicateKeys() throws Exception {
        String lipok = create("lipoks", Map.of("name", "Lipok"));

        send(HttpMethod.POST, "/api/lipoks/" + lipok + "/gos", Map.of("name", "New Go", "customProperties",
                List.of(Map.of("key", "a", "value", "1"), Map.of("key", "a", "value", "2")))).andExpect(status().isBadRequest());

        assertEquals(0, get("/api/lipoks/" + lipok).get("gos").size());
    }
}
