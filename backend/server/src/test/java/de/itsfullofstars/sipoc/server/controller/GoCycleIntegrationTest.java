// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.controller;

import com.fasterxml.jackson.databind.JsonNode;
import de.itsfullofstars.sipoc.server.model.Go;
import de.itsfullofstars.sipoc.server.repository.GoRepository;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A Go must never become its own ancestor; such a cycle used to make the hierarchy endpoint loop forever. */
class GoCycleIntegrationTest extends ApiTestSupport {

    @Autowired
    private GoRepository goRepository;

    @Test
    void parent_self_isRejected() throws Exception {
        String go = create("gos", Map.of("name", "Self"));

        send(HttpMethod.PATCH, "/api/gos/" + go, Map.of("parentId", go)).andExpect(status().isBadRequest());

        assertTrue(get("/api/gos/" + go).get("parentId").isNull());
    }

    @Test
    void parent_descendant_isRejected() throws Exception {
        String top = create("gos", Map.of("name", "Top"));
        String middle = create("gos", Map.of("name", "Middle", "parentId", top));
        String bottom = create("gos", Map.of("name", "Bottom", "parentId", middle));

        send(HttpMethod.PATCH, "/api/gos/" + top, Map.of("parentId", bottom)).andExpect(status().isBadRequest());

        JsonNode root = get("/api/gos/" + bottom + "/hierarchy").get(0);
        assertEquals(top, root.get("id").asText());
    }

    @Test
    void parent_otherBranch_isAccepted() throws Exception {
        String first = create("gos", Map.of("name", "First"));
        String second = create("gos", Map.of("name", "Second"));
        String child = create("gos", Map.of("name", "Child", "parentId", first));

        assertEquals(second, patch("/api/gos/" + child, Map.of("parentId", second)).get("parentId").asText());
    }

    @Test
    void hierarchy_withExistingCycle_failsInsteadOfHanging() throws Exception {
        String a = create("gos", Map.of("name", "A"));
        String b = create("gos", Map.of("name", "B", "parentId", a));
        setParent(a, b);
        try {
            assertTimeoutPreemptively(Duration.ofSeconds(10), () ->
                    assertThrows(ServletException.class, () -> send(HttpMethod.GET, "/api/gos/" + a + "/hierarchy", null)));
        } finally {
            setParent(a, null);
        }
    }

    /** Writes the parent directly, bypassing the service check. */
    private void setParent(String id, String parentId) {
        Go go = goRepository.findById(id).orElseThrow();
        go.setParent(parentId == null ? null : goRepository.findById(parentId).orElseThrow());
        goRepository.save(go);
    }
}
