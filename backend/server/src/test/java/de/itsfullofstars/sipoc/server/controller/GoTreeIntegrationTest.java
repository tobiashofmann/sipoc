// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.controller;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The tree contains all levels and is built with a single query. */
class GoTreeIntegrationTest extends ApiTestSupport {

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void tree_returnsNestedNodesWithOneQuery() throws Exception {
        String root = create("gos", Map.of("name", "Root", "description", "Text", "category", "Cat"));
        String child = create("gos", Map.of("name", "Child", "parentId", root));
        create("gos", Map.of("name", "Sibling", "parentId", root));
        String grandchild = create("gos", Map.of("name", "Grandchild", "parentId", child));
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        JsonNode tree = get("/api/gos/tree");

        assertEquals(1, statistics.getPrepareStatementCount());
        statistics.setStatisticsEnabled(false);
        JsonNode rootNode = find(tree, root);
        assertEquals("Text", rootNode.get("description").asText());
        assertEquals("Cat", rootNode.get("category").asText());
        assertEquals(2, rootNode.get("children").size());
        JsonNode children = find(rootNode.get("children"), child).get("children");
        assertEquals(grandchild, children.get(0).get("id").asText());
    }

    private JsonNode find(JsonNode nodes, String id) {
        for (JsonNode node : nodes) {
            if (node.get("id").asText().equals(id)) return node;
        }
        throw new AssertionError("Node not found: " + id);
    }
}
