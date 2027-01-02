// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Client errors must return a matching 4xx status with a reason, never a 500 or an empty body. */
class ApiErrorIntegrationTest extends ApiTestSupport {

    @Test
    void deleteEntityInUse_returns409AndKeepsIt() throws Exception {
        String lipok = create("lipoks", Map.of("name", "Lipok"));
        String partner = create("business-partners", Map.of("name", "In use"));
        post("/api/lipoks/" + lipok + "/suppliers/" + partner, null);

        send(HttpMethod.DELETE, "/api/business-partners/" + partner, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("The entity is still in use or conflicts with existing data"));

        assertEquals("In use", get("/api/business-partners/" + partner).get("name").asText());
    }

    @Test
    void createWithoutName_returns400() throws Exception {
        for (String segment : List.of("lipoks", "gos", "business-partners", "inputs", "outputs", "process-steps")) {
            send(HttpMethod.POST, "/api/" + segment, segment.endsWith("puts") ? Map.of("type", "TEXT") : Map.of())
                    .andExpect(status().isBadRequest());
        }
        send(HttpMethod.POST, "/api/lipoks", Map.of("name", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(startsWith("name ")));
    }

    @Test
    void invalidFields_return400() throws Exception {
        String input = create("inputs", Map.of("name", "Input", "type", "TEXT"));
        String tooLong = "x".repeat(2001);

        send(HttpMethod.POST, "/api/lipoks", Map.of("name", "x", "description", tooLong)).andExpect(status().isBadRequest());
        send(HttpMethod.PATCH, "/api/inputs/" + input, Map.of("description", tooLong)).andExpect(status().isBadRequest());
        send(HttpMethod.PATCH, "/api/inputs/" + input, Map.of("name", "")).andExpect(status().isBadRequest());
        send(HttpMethod.PATCH, "/api/inputs/" + input, Map.of("type", "BOGUS")).andExpect(status().isBadRequest());
        send(HttpMethod.POST, "/api/inputs", Map.of("name", "x", "type", "BOGUS")).andExpect(status().isBadRequest());
        send(HttpMethod.POST, "/api/inputs", Map.of("name", "x")).andExpect(status().isBadRequest());
        send(HttpMethod.POST, "/api/gos", Map.of("name", "x", "customProperties", List.of(Map.of("value", "no key"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidPaging_returns400() throws Exception {
        send(HttpMethod.GET, "/api/lipoks?size=0", null).andExpect(status().isBadRequest());
        send(HttpMethod.GET, "/api/lipoks?sort=bogus,asc", null).andExpect(status().isBadRequest());
        send(HttpMethod.GET, "/api/gos?sort=bogus", null).andExpect(status().isBadRequest());
    }

    @Test
    void unknownIds_return404WithReason() throws Exception {
        String lipok = create("lipoks", Map.of("name", "Lipok"));

        for (String segment : List.of("lipoks", "gos", "business-partners", "inputs", "outputs", "process-steps")) {
            send(HttpMethod.PATCH, "/api/" + segment + "/unknown", Map.of("name", "x")).andExpect(status().isNotFound());
        }
        send(HttpMethod.POST, "/api/lipoks/" + lipok + "/suppliers/unknown", null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Supplier not found"));
    }

    /** The API docs also read this exception handler, which needs a springdoc version made for Spring Boot 4. */
    @Test
    void apiDocs_areGenerated() throws Exception {
        assertTrue(get("/v3/api-docs").get("paths").has("/api/lipoks/{id}"));
    }

    @Test
    void violatedRule_returns400WithReason() throws Exception {
        String lipok = create("lipoks", Map.of("name", "Lipok"));

        send(HttpMethod.DELETE, "/api/lipoks/" + lipok + "/suppliers/unknown", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Supplier not part of this Lipok"));
    }
}
