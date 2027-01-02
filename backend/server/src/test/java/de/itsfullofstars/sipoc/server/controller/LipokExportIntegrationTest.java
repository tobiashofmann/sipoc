// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.controller;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Content and packaging of the Markdown export, and comment editing. */
class LipokExportIntegrationTest extends ApiTestSupport {

    @Test
    void export_alignsColumnsByRowAndOmitsComments() throws Exception {
        String base = "/api/lipoks/" + create("lipoks", Map.of("name", "Export"));
        post(base + "/suppliers/" + create("business-partners", Map.of("name", "S1")), null);
        post(base + "/suppliers/" + create("business-partners", Map.of("name", "S2")), null);
        post(base + "/inputs/" + create("inputs", Map.of("name", "I1", "type", "TEXT")), null);
        post(base + "/comments", Map.of("content", "Secret remark"));

        String markdown = text(HttpMethod.GET, base + "/export", null);

        assertTrue(markdown.contains("| Lieferant | Input | Prozess | Output | Kunde |\n"), markdown);
        assertTrue(markdown.contains("| S1 | I1 |  |  |  |\n| S2 |  |  |  |  |\n"), markdown);
        assertFalse(markdown.contains("Secret remark"), markdown);
    }

    @Test
    void exportAll_containsOneFilePerLipok() throws Exception {
        String id = create("lipoks", Map.of("name", "Zip: a/b"));

        byte[] zip = send(HttpMethod.GET, "/api/lipoks/export", null).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        List<String> names = new ArrayList<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) names.add(entry.getName());
        }
        assertTrue(names.contains(id + "_Zip__a_b.md"), names.toString());
    }

    @Test
    void comments_areNumberedEditedAndDeleted() throws Exception {
        String base = "/api/lipoks/" + create("lipoks", Map.of("name", "Comments"));
        post(base + "/comments", Map.of("content", "First"));
        JsonNode second = post(base + "/comments", Map.of("content", "Second")).get("comments").get(1);
        assertEquals(2, second.get("number").asInt());
        String path = base + "/comments/" + second.get("id").asLong();

        assertEquals("Edited", patch(path, Map.of("content", "Edited")).get("comments").get(1).get("content").asText());
        String other = "/api/lipoks/" + create("lipoks", Map.of("name", "Other"));
        send(HttpMethod.DELETE, other + "/comments/" + second.get("id").asLong(), null).andExpect(status().is4xxClientError());
        assertEquals(1, json(HttpMethod.DELETE, path, null).get("comments").size());
    }
}
