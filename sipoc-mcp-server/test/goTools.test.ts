// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

import { afterEach, describe, it } from "node:test";
import assert from "node:assert/strict";
import { connectClient, jsonResponse, mockFetch, textOf } from "./helpers.js";

let restore: (() => void) | undefined;
afterEach(() => restore?.());

describe("sipoc_go_hierarchy", () => {
  for (const hierarchy of [[{ id: "1", name: "Root", children: [{ id: "2", name: "Child", children: [] }] }], []]) {
    it(`returns ${hierarchy.length} root node(s) as a structured object`, async () => {
      const m = mockFetch(() => jsonResponse(hierarchy));
      restore = m.restore;
      const { client, close } = await connectClient();
      const res = await client.callTool({ name: "sipoc_go_hierarchy", arguments: { goId: "2" } });
      await close();

      assert.equal(m.requests[0].url.pathname, "/api/gos/2/hierarchy");
      assert.deepEqual(res.structuredContent, { hierarchy });
      assert.deepEqual(JSON.parse(textOf(res)), { hierarchy });
    });
  }
});
