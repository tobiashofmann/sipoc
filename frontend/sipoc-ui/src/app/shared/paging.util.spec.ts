// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { BusinessPartnerService } from '../business-partners/business-partner.service';
import { GoService } from '../gos/go.service';
import { EntryCatalogService } from '../sipocs/entry-catalog.service';
import { SipocService } from '../sipocs/sipoc.service';

describe('loading complete lists', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  const cases: [string, string, string, () => Observable<{ name: string }[]>][] = [
    ['SIPOCs', 'lipoks', 'id,asc', () => TestBed.inject(SipocService).listAll()],
    ['business partners', 'business-partners', 'id,asc', () => TestBed.inject(BusinessPartnerService).listAll()],
    ['Gos', 'gos', 'id', () => TestBed.inject(GoService).listAll()],
    ['inputs', 'inputs', 'id,asc', () => TestBed.inject(EntryCatalogService).listAll('input')],
  ];

  for (const [label, path, sort, listAll] of cases) {
    it(`requests every page of ${label} and sorts by name`, () => {
      let names: string[] | undefined;
      listAll().subscribe((all) => (names = all.map((e) => e.name)));

      const pages = [['c', 'a'], ['d'], ['b']];
      pages.forEach((content, number) => {
        const request = http.expectOne((r) => r.url === `${environment.apiBaseUrl}/${path}` && r.params.get('page') === String(number));
        expect(request.request.params.get('sort')).toBe(sort);
        request.flush({ content: content.map((name) => ({ id: name, name })), number, totalPages: pages.length });
      });

      expect(names).toEqual(['a', 'b', 'c', 'd']);
    });
  }

  it('returns an empty list when there are no entries', () => {
    let result: unknown[] | undefined;
    TestBed.inject(SipocService).listAll().subscribe((all) => (result = all));
    http.expectOne((r) => r.url === `${environment.apiBaseUrl}/lipoks`).flush({ content: [], number: 0, totalPages: 0 });
    expect(result).toEqual([]);
  });

  it('passes on an error from a later page', () => {
    let failed = false;
    TestBed.inject(SipocService).listAll().subscribe({ error: () => (failed = true) });
    http.expectOne((r) => r.params.get('page') === '0').flush({ content: [], number: 0, totalPages: 2 });
    http.expectOne((r) => r.params.get('page') === '1').flush(null, { status: 500, statusText: 'Error' });
    expect(failed).toBeTrue();
  });
});
