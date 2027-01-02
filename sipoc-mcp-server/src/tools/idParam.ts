// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

import { z } from "zod";

/**
 * Schema for an id that becomes part of a request path. Backend ids are UUIDs; anything that could
 * change the path (slashes, dots, query characters) is rejected so a tool only reaches its own resource.
 */
export const idParam = (description: string) =>
  z
    .string()
    .regex(/^[A-Za-z0-9_-]+$/, "must be a plain id (letters, digits, - and _)")
    .describe(description);
