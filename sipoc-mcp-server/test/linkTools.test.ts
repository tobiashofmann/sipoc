// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

import { afterEach, describe, it } from "node:test";
import assert from "node:assert/strict";
import { connectClient, jsonResponse, mockFetch } from "./helpers.js";

let restore: (() => void) | undefined;
afterEach(() => restore?.());

describe("Lipok link tools", () => {
  it("document that omitted fields remove the link", async () => {
    const { client, close } = await connectClient();
    const tools = (await client.listTools()).tools;
    await close();

    for (const [name, fields] of [
      ["sipoc_lipok_link_input", ["supplierId", "processStepId"]],
      ["sipoc_lipok_link_output", ["processStepId"]],
    ] as const) {
      const tool = tools.find((t) => t.name === name);
      assert.match(tool?.description ?? "", /omitting .* removes/i);
      for (const field of fields) {
        const schema = tool?.inputSchema.properties?.[field] as { description?: string };
        assert.match(schema.description ?? "", /Omit to remove the link/);
      }
    }
  });

  it("send only the fields that were passed", async () => {
    const m = mockFetch(() => jsonResponse({ id: "L1" }));
    restore = m.restore;
    const { client, close } = await connectClient();
    await client.callTool({ name: "sipoc_lipok_link_input", arguments: { lipokId: "L1", lipokInputId: 5, processStepId: "P1" } });
    await close();

    assert.equal(m.requests[0].url.pathname, "/api/lipoks/L1/inputs/5/link");
    assert.deepEqual(m.requests[0].body, { processStepId: "P1" });
  });
});
