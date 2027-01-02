// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.controller;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Comment numbers are sequential per Lipok and never reused. */
class LipokCommentNumberIntegrationTest extends ApiTestSupport {

    @Test
    void delete_doesNotReuseNumber() throws Exception {
        String lipok = create("lipoks", Map.of("name", "Comments"));
        addComment(lipok);
        addComment(lipok);
        long last = addComment(lipok).get("id").asLong();

        send(HttpMethod.DELETE, "/api/lipoks/" + lipok + "/comments/" + last, null).andExpect(status().isOk());

        assertEquals(4, addComment(lipok).get("number").asInt());
    }

    @Test
    void deleteAll_doesNotRestartNumbering() throws Exception {
        String lipok = create("lipoks", Map.of("name", "Comments"));
        long only = addComment(lipok).get("id").asLong();
        send(HttpMethod.DELETE, "/api/lipoks/" + lipok + "/comments/" + only, null).andExpect(status().isOk());

        assertEquals(2, addComment(lipok).get("number").asInt());
    }

    @Test
    void numbers_startAtOnePerLipok() throws Exception {
        addComment(create("lipoks", Map.of("name", "First")));

        assertEquals(1, addComment(create("lipoks", Map.of("name", "Second"))).get("number").asInt());
    }

    /** Adds a comment and returns it (the newest one is last). */
    private JsonNode addComment(String lipokId) throws Exception {
        JsonNode comments = post("/api/lipoks/" + lipokId + "/comments", Map.of("content", "Text")).get("comments");
        return comments.get(comments.size() - 1);
    }
}
