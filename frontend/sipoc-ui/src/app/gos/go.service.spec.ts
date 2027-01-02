// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { BusinessPartnerService } from '../business-partners/business-partner.service';
import { GoService } from './go.service';

describe('GoService and BusinessPartnerService', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  const gos = () => TestBed.inject(GoService);
  const partners = () => TestBed.inject(BusinessPartnerService);
  const calls: [string, string, unknown, () => Observable<unknown>][] = [
    ['GET', 'gos/1', null, () => gos().get('1')],
    ['GET', 'gos/1/hierarchy', null, () => gos().hierarchy('1')],
    ['POST', 'gos', { name: 'A' }, () => gos().create({ name: 'A' })],
    ['PATCH', 'gos/1', { name: 'B' }, () => gos().update('1', { name: 'B' })],
    ['DELETE', 'gos/1', null, () => gos().delete('1')],
    ['GET', 'business-partners/1', null, () => partners().get('1')],
    ['POST', 'business-partners', { name: 'A' }, () => partners().create({ name: 'A' })],
    ['PATCH', 'business-partners/1', { name: 'B' }, () => partners().update('1', { name: 'B' })],
    ['DELETE', 'business-partners/1', null, () => partners().delete('1')],
  ];
  for (const [method, path, body, call] of calls) {
    it(`calls ${method} /${path}`, () => {
      call().subscribe();
      const { request } = http.expectOne(`${environment.apiBaseUrl}/${path}`);
      expect(request.method).toBe(method);
      expect(request.body).toEqual(body);
    });
  }
});
