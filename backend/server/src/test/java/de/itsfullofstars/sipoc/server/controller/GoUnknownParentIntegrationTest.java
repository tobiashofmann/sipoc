// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** An unknown parentId is an error and must not be dropped silently. */
class GoUnknownParentIntegrationTest extends ApiTestSupport {

    private static final Map<String, String> UNKNOWN_PARENT = Map.of("name", "Orphan", "parentId", "does-not-exist");

    @Test
    void create_withUnknownParent_isRejected() throws Exception {
        send(HttpMethod.POST, "/api/gos", UNKNOWN_PARENT).andExpect(status().isBadRequest());
    }

    @Test
    void patch_withUnknownParent_isRejectedAndKeepsParent() throws Exception {
        String parent = create("gos", Map.of("name", "Parent"));
        String child = create("gos", Map.of("name", "Child", "parentId", parent));

        send(HttpMethod.PATCH, "/api/gos/" + child, UNKNOWN_PARENT).andExpect(status().isBadRequest());

        assertEquals(parent, get("/api/gos/" + child).get("parentId").asText());
        assertEquals("Child", get("/api/gos/" + child).get("name").asText());
    }

    @Test
    void createOnLipok_withUnknownParent_isRejected() throws Exception {
        String lipok = create("lipoks", Map.of("name", "Lipok"));

        send(HttpMethod.POST, "/api/lipoks/" + lipok + "/gos", UNKNOWN_PARENT).andExpect(status().isBadRequest());

        assertEquals(0, get("/api/lipoks/" + lipok).get("gos").size());
    }
}
