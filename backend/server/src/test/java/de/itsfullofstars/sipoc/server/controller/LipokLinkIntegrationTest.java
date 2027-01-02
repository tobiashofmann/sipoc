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

/** Link rules of ADR 0007: links may only reference entities attached to the same Lipok. */
class LipokLinkIntegrationTest extends ApiTestSupport {

    @Test
    void inputLink_setAndClear() throws Exception {
        Sample s = new Sample();
        String path = s.base + "/inputs/" + s.lipokInputId + "/link";

        JsonNode linked = patch(path, Map.of("supplierId", s.partner, "processStepId", s.stepA)).get("inputs").get(0);
        assertEquals(s.partner, linked.get("supplierId").asText());
        assertEquals(s.stepA, linked.get("processStepId").asText());

        JsonNode cleared = patch(path, Map.of()).get("inputs").get(0);
        assertTrue(cleared.get("supplierId").isNull());
        assertTrue(cleared.get("processStepId").isNull());
    }

    @Test
    void inputLink_rejectsForeignSupplier() throws Exception {
        Sample s = new Sample();
        String foreign = create("business-partners", Map.of("name", "Foreign"));

        send(HttpMethod.PATCH, s.base + "/inputs/" + s.lipokInputId + "/link", Map.of("supplierId", foreign))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void link_rejectsForeignProcessStep() throws Exception {
        Sample s = new Sample();
        Map<String, String> link = Map.of("processStepId", create("process-steps", Map.of("name", "Foreign")));

        send(HttpMethod.PATCH, s.base + "/inputs/" + s.lipokInputId + "/link", link).andExpect(status().is4xxClientError());
        send(HttpMethod.PATCH, s.base + "/outputs/" + s.lipokOutputId + "/link", link).andExpect(status().is4xxClientError());
    }

    @Test
    void outputCustomer_addAndRemove() throws Exception {
        Sample s = new Sample();
        String path = s.base + "/outputs/" + s.lipokOutputId + "/customers/" + s.partner;

        post(path, null);
        JsonNode customerIds = post(path, null).get("outputs").get(0).get("customerIds");
        assertEquals(1, customerIds.size());
        assertEquals(s.partner, customerIds.get(0).asText());

        assertEquals(0, json(HttpMethod.DELETE, path, null).get("outputs").get(0).get("customerIds").size());
    }

    @Test
    void outputCustomer_rejectsForeignPartner() throws Exception {
        Sample s = new Sample();
        String foreign = create("business-partners", Map.of("name", "Foreign"));

        send(HttpMethod.POST, s.base + "/outputs/" + s.lipokOutputId + "/customers/" + foreign, null)
                .andExpect(status().is4xxClientError());
    }

    @Test
    void predecessor_validChainAndClear() throws Exception {
        Sample s = new Sample();

        setPredecessor(s, s.rowB, s.rowA);
        assertEquals(s.rowA, step(s, s.rowB).get("predecessorId").asLong());

        patch(s.base + "/process-steps/" + s.rowB + "/link", Map.of());
        assertTrue(step(s, s.rowB).get("predecessorId").isNull());
    }

    @Test
    void predecessor_selfAndCycle_areRejected() throws Exception {
        Sample s = new Sample();
        setPredecessor(s, s.rowB, s.rowA);
        setPredecessor(s, s.rowC, s.rowB);

        for (long predecessor : new long[] {s.rowA, s.rowB, s.rowC}) {
            send(HttpMethod.PATCH, s.base + "/process-steps/" + s.rowA + "/link", Map.of("predecessorId", predecessor))
                    .andExpect(status().is4xxClientError());
        }
        assertTrue(step(s, s.rowA).get("predecessorId").isNull());
    }

    @Test
    void detach_cascadesLinkCleanup() throws Exception {
        Sample s = new Sample();
        patch(s.base + "/inputs/" + s.lipokInputId + "/link", Map.of("supplierId", s.partner, "processStepId", s.stepA));
        patch(s.base + "/outputs/" + s.lipokOutputId + "/link", Map.of("processStepId", s.stepA));
        post(s.base + "/outputs/" + s.lipokOutputId + "/customers/" + s.partner, null);
        setPredecessor(s, s.rowB, s.rowA);

        json(HttpMethod.DELETE, s.base + "/suppliers/" + s.partner, null);
        json(HttpMethod.DELETE, s.base + "/customers/" + s.partner, null);
        json(HttpMethod.DELETE, s.base + "/process-steps/" + s.stepA, null);

        JsonNode lipok = get(s.base);
        assertTrue(lipok.get("inputs").get(0).get("supplierId").isNull());
        assertTrue(lipok.get("inputs").get(0).get("processStepId").isNull());
        assertTrue(lipok.get("outputs").get(0).get("processStepId").isNull());
        assertEquals(0, lipok.get("outputs").get(0).get("customerIds").size());
        assertTrue(step(s, s.rowB).get("predecessorId").isNull());
        assertEquals(2, lipok.get("processSteps").size());
    }

    @Test
    void detach_notAttached_isRejected() throws Exception {
        Sample s = new Sample();
        for (String segment : List.of("suppliers", "customers", "inputs", "outputs", "process-steps", "gos")) {
            send(HttpMethod.DELETE, s.base + "/" + segment + "/unknown", null).andExpect(status().is4xxClientError());
        }
    }

    private void setPredecessor(Sample s, long row, long predecessor) throws Exception {
        patch(s.base + "/process-steps/" + row + "/link", Map.of("predecessorId", predecessor));
    }

    private JsonNode step(Sample s, long row) throws Exception {
        for (JsonNode step : get(s.base).get("processSteps")) {
            if (step.get("lipokProcessStepId").asLong() == row) return step;
        }
        throw new AssertionError("Step not found: " + row);
    }

    /** A Lipok with one partner in both roles, one input, one output and three process steps. */
    private class Sample {
        final String base = "/api/lipoks/" + create("lipoks", Map.of("name", "Links"));
        final String partner = create("business-partners", Map.of("name", "Partner"));
        final String stepA = create("process-steps", Map.of("name", "A"));
        final long lipokInputId;
        final long lipokOutputId;
        final long rowA;
        final long rowB;
        final long rowC;

        Sample() throws Exception {
            post(base + "/suppliers/" + partner, null);
            post(base + "/customers/" + partner, null);
            post(base + "/inputs/" + create("inputs", Map.of("name", "Input", "type", "TEXT")), null);
            post(base + "/outputs/" + create("outputs", Map.of("name", "Output", "type", "DOCUMENT")), null);
            post(base + "/process-steps/" + stepA, null);
            post(base + "/process-steps/" + create("process-steps", Map.of("name", "B")), null);
            JsonNode lipok = post(base + "/process-steps/" + create("process-steps", Map.of("name", "C")), null);
            lipokInputId = lipok.get("inputs").get(0).get("lipokInputId").asLong();
            lipokOutputId = lipok.get("outputs").get(0).get("lipokOutputId").asLong();
            rowA = lipok.get("processSteps").get(0).get("lipokProcessStepId").asLong();
            rowB = lipok.get("processSteps").get(1).get("lipokProcessStepId").asLong();
            rowC = lipok.get("processSteps").get(2).get("lipokProcessStepId").asLong();
        }
    }
}
