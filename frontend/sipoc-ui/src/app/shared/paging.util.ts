// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

import { EMPTY, Observable, expand, map, reduce } from 'rxjs';
import { Page } from '../business-partners/business-partner.model';

/** Page size for loading complete lists. */
export const FETCH_ALL_PAGE_SIZE = 100;

/**
 * Loads every page one after the other and returns all entries sorted by name. Lists and pickers
 * filter and sort in the browser, so they need the complete data. `fetchPage` must use a stable
 * sort order, otherwise entries can be skipped or repeated between pages.
 */
export function fetchAllPages<T extends { name: string }>(fetchPage: (page: number) => Observable<Page<T>>): Observable<T[]> {
  return fetchPage(0).pipe(
    expand((page) => (page.number + 1 < page.totalPages ? fetchPage(page.number + 1) : EMPTY)),
    reduce((all, page) => all.concat(page.content), [] as T[]),
    map((all) => all.sort((a, b) => a.name.localeCompare(b.name))),
  );
}
