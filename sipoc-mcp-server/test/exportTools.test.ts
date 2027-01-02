// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

import { afterEach, describe, it } from "node:test";
import assert from "node:assert/strict";
import { readFile, rm } from "node:fs/promises";
import { connectClient, mockFetch, textOf } from "./helpers.js";

let restore: (() => void) | undefined;
afterEach(() => restore?.());

describe("Lipok export tools", () => {
  for (const [name, args, extension] of [
    ["sipoc_lipok_export_one", { lipokId: "L1" }, ".md"],
    ["sipoc_lipok_export_all", {}, ".zip"],
  ] as const) {
    it(`${name} saves the response as ${extension}`, async () => {
      const m = mockFetch(() => new Response("# Content"));
      restore = m.restore;
      const { client, close } = await connectClient();
      const { path, bytes } = JSON.parse(textOf(await client.callTool({ name, arguments: args })));
      await close();

      try {
        assert.ok(path.endsWith(extension), path);
        assert.equal(bytes, 9);
        assert.equal(await readFile(path, "utf8"), "# Content");
      } finally {
        await rm(path, { force: true });
      }
    });
  }
});
