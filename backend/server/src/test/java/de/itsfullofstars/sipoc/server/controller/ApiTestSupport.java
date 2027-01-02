// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Shared helpers for integration tests that call the REST API through MockMvc against H2. */
@SpringBootTest
@AutoConfigureMockMvc
abstract class ApiTestSupport {

    @Autowired
    protected MockMvc mockMvc;

    protected final ObjectMapper objectMapper = new ObjectMapper();

    /** Sends a request, with {@code body} as JSON unless it is {@code null}. */
    protected ResultActions send(HttpMethod method, String path, Object body) throws Exception {
        var builder = request(method, path);
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
        }
        return mockMvc.perform(builder);
    }

    /** Sends a request that must succeed and returns the response body. */
    protected String text(HttpMethod method, String path, Object body) throws Exception {
        return send(method, path, body).andExpect(status().is2xxSuccessful())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    /** Sends a request that must succeed and returns the parsed JSON response. */
    protected JsonNode json(HttpMethod method, String path, Object body) throws Exception {
        return objectMapper.readTree(text(method, path, body));
    }

    protected JsonNode get(String path) throws Exception {
        return json(HttpMethod.GET, path, null);
    }

    protected JsonNode post(String path, Object body) throws Exception {
        return json(HttpMethod.POST, path, body);
    }

    protected JsonNode patch(String path, Object body) throws Exception {
        return json(HttpMethod.PATCH, path, body);
    }

    /** Creates an entity under {@code /api/<segment>} and returns its id. */
    protected String create(String segment, Map<String, ?> body) throws Exception {
        return post("/api/" + segment, body).get("id").asText();
    }
}
