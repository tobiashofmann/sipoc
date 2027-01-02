// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.controller;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The Go list accepts the same sort parameter format as the other lists, plus several fields. */
class GoSortIntegrationTest extends ApiTestSupport {

    @Test
    void sort_singleParameterWithDirection() throws Exception {
        createSample("single");

        assertEquals(List.of("single-C", "single-B", "single-A"), names("sort=name,desc", "single"));
        assertEquals(List.of("single-A", "single-B", "single-C"), names("sort=name,asc", "single"));
        assertEquals(List.of("single-A", "single-B", "single-C"), names("sort=name", "single"));
    }

    @Test
    void sort_severalParameters() throws Exception {
        createSample("multi");

        assertEquals(List.of("multi-C", "multi-A", "multi-B"), names("sort=category,desc&sort=name,asc", "multi"));
    }

    private void createSample(String prefix) throws Exception {
        create("gos", Map.of("name", prefix + "-B", "category", "1"));
        create("gos", Map.of("name", prefix + "-C", "category", "2"));
        create("gos", Map.of("name", prefix + "-A", "category", "1"));
    }

    private List<String> names(String query, String prefix) throws Exception {
        List<String> names = new ArrayList<>();
        for (JsonNode go : get("/api/gos?size=1000&" + query).get("content")) {
            if (go.get("name").asText().startsWith(prefix)) names.add(go.get("name").asText());
        }
        return names;
    }
}
