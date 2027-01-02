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

/** CRUD behavior shared by every entity, plus partner and Go reads. */
class MasterDataIntegrationTest extends ApiTestSupport {

    private static final List<String> SEGMENTS =
            List.of("lipoks", "gos", "business-partners", "inputs", "outputs", "process-steps");

    @Test
    void crud_createReadPatchDelete() throws Exception {
        for (String segment : SEGMENTS) {
            String path = "/api/" + segment + "/" + create(segment, body(segment));
            assertEquals("Name", get(path).get("name").asText(), segment);
            assertEquals("system", get(path).get("audit").get("createdBy").asText(), segment);

            patch(path, Map.of("name", "New"));
            assertEquals("New", get(path).get("name").asText(), segment);
            assertEquals("Text", get(path).get("description").asText(), segment);

            send(HttpMethod.DELETE, path, null).andExpect(status().isNoContent());
            send(HttpMethod.GET, path, null).andExpect(status().isNotFound());
        }
    }

    @Test
    void list_isPaginated() throws Exception {
        for (String segment : SEGMENTS) {
            create(segment, body(segment));
            create(segment, body(segment));

            JsonNode page = get("/api/" + segment + "?page=1&size=1");

            assertEquals(1, page.get("content").size(), segment);
            assertEquals(1, page.get("number").asInt(), segment);
            assertTrue(page.get("totalElements").asInt() >= 2, segment);
        }
    }

    @Test
    void partnerInputLink_isIdempotent() throws Exception {
        String partner = create("business-partners", body("business-partners"));
        String path = "/api/business-partners/" + partner + "/inputs/" + create("inputs", body("inputs"));

        post(path, null);
        assertEquals(1, post(path, null).get("inputs").size());
        json(HttpMethod.DELETE, path, null);
        assertEquals(0, json(HttpMethod.DELETE, path, null).get("inputs").size());
    }

    @Test
    void go_hierarchyAndUsages() throws Exception {
        String root = create("gos", body("gos"));
        String child = create("gos", Map.of("name", "Child", "parentId", root));
        String lipok = create("lipoks", body("lipoks"));
        assertEquals(1, post("/api/lipoks/" + lipok + "/gos/" + child, null).get("gos").size());

        JsonNode hierarchy = get("/api/gos/" + child + "/hierarchy");
        assertEquals(root, hierarchy.get(0).get("id").asText());
        assertEquals(child, hierarchy.get(0).get("children").get(0).get("id").asText());
        assertEquals(lipok, get("/api/gos/" + child).get("lipokUsages").get(0).get("lipokId").asText());

        assertEquals(0, json(HttpMethod.DELETE, "/api/lipoks/" + lipok + "/gos/" + child, null).get("gos").size());
    }

    private Map<String, String> body(String segment) {
        return segment.endsWith("puts")
                ? Map.of("name", "Name", "description", "Text", "type", "TEXT")
                : Map.of("name", "Name", "description", "Text");
    }
}
