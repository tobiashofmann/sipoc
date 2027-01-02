// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

import { afterEach, describe, it } from "node:test";
import assert from "node:assert/strict";
import { connectClient, jsonResponse, mockFetch } from "./helpers.js";

let restore: (() => void) | undefined;
afterEach(() => restore?.());

describe("sipoc_go_update", () => {
  it("passes clearFields to the backend", async () => {
    const m = mockFetch(() => jsonResponse({ id: "1" }));
    restore = m.restore;
    const { client, close } = await connectClient();
    await client.callTool({ name: "sipoc_go_update", arguments: { id: "1", clearFields: ["parentId"] } });
    await close();

    assert.deepEqual(m.requests[0].body, { clearFields: ["parentId"] });
  });
});
