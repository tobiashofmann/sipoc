// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

import { HttpHeaders, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { DownloadedFile, SipocService } from './sipoc.service';

describe('SipocService', () => {
  const base = `${environment.apiBaseUrl}/lipoks`;
  let service: SipocService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(SipocService);
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  const calls: [string, string, unknown, () => Observable<unknown>][] = [
    ['GET', '/1', null, () => service.get('1')],
    ['POST', '', { name: 'A' }, () => service.create({ name: 'A' })],
    ['PATCH', '/1', { name: 'B' }, () => service.update('1', { name: 'B' })],
    ['DELETE', '/1', null, () => service.delete('1')],
    ['POST', '/1/process-steps/p', null, () => service.attach('1', 'processStep', 'p')],
    ['DELETE', '/1/gos/g', null, () => service.detach('1', 'go', 'g')],
    ['PATCH', '/1/inputs/reorder', { orderedIds: ['b', 'a'] }, () => service.reorder('1', 'input', ['b', 'a'])],
    ['PATCH', '/1/inputs/5/link', { supplierId: 's', processStepId: null }, () => service.linkInputSupplier('1', 5, 's', null)],
    ['PATCH', '/1/process-steps/5/link', { predecessorId: 4 }, () => service.setProcessStepPredecessor('1', 5, 4)],
    ['POST', '/1/outputs/5/customers/c', null, () => service.addOutputCustomer('1', 5, 'c')],
    ['DELETE', '/1/outputs/5/customers/c', null, () => service.removeOutputCustomer('1', 5, 'c')],
    ['POST', '/1/comments', { content: 'x' }, () => service.addComment('1', 'x')],
    ['PATCH', '/1/comments/2', { content: 'y' }, () => service.updateComment('1', 2, 'y')],
    ['DELETE', '/1/comments/2', null, () => service.removeComment('1', 2)],
  ];
  for (const [method, path, body, call] of calls) {
    it(`calls ${method} /lipoks${path}`, () => {
      call().subscribe();
      const { request } = http.expectOne(base + path);
      expect(request.method).toBe(method);
      expect(request.body).toEqual(body);
    });
  }

  it('names a download after the Content-Disposition header, with a fallback', () => {
    const files: DownloadedFile[] = [];
    service.exportOne('1', 'fallback.md').subscribe((f) => files.push(f));
    http.expectOne(`${base}/1/export`).flush(new Blob(['#']), {
      headers: new HttpHeaders({ 'Content-Disposition': 'attachment; filename="server.md"' }),
    });
    service.exportAll().subscribe((f) => files.push(f));
    http.expectOne(`${base}/export`).flush(new Blob(['zip']));

    expect(files.map((f) => f.filename)).toEqual(['server.md', 'lipok-export.zip']);
  });
});
