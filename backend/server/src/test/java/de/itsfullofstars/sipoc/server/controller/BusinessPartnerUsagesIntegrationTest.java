// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.controller;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Every response for an existing partner includes where the partner is used. */
class BusinessPartnerUsagesIntegrationTest extends ApiTestSupport {

    @Test
    void updateAndInputLinks_returnLipokUsages() throws Exception {
        String lipok = create("lipoks", Map.of("name", "Usage"));
        String partner = create("business-partners", Map.of("name", "Before"));
        String input = create("inputs", Map.of("name", "Input", "type", "TEXT"));
        String path = "/api/business-partners/" + partner;
        post("/api/lipoks/" + lipok + "/suppliers/" + partner, null);

        assertUsedIn(lipok, patch(path, Map.of("name", "After")));
        assertUsedIn(lipok, post(path + "/inputs/" + input, null));
        assertUsedIn(lipok, json(HttpMethod.DELETE, path + "/inputs/" + input, null));
        assertUsedIn(lipok, get(path));
    }

    private void assertUsedIn(String lipokId, JsonNode partner) {
        assertEquals(1, partner.get("lipokUsages").size());
        assertEquals(lipokId, partner.get("lipokUsages").get(0).get("lipokId").asText());
    }
}
