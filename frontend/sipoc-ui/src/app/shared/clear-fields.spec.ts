// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { environment } from '../../environments/environment';
import { BusinessPartnerDetailComponent } from '../business-partners/business-partner-detail.component';
import { GoDetailComponent } from '../gos/go-detail.component';
import { SipocDetailComponent } from '../sipocs/sipoc-detail.component';

describe('clearing fields', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([]), provideTranslateService()] });
    http = TestBed.inject(HttpTestingController);
  });

  it('sends an empty description for SIPOCs and business partners', () => {
    const sipoc = TestBed.createComponent(SipocDetailComponent).componentInstance;
    const partner = TestBed.createComponent(BusinessPartnerDetailComponent).componentInstance;
    for (const [component, path] of [[sipoc, 'lipoks'], [partner, 'business-partners']] as const) {
      component.id = '1';
      component.editName = 'Name';
      component.editDescription = ' ';
      component.save();
      const request = http.expectOne(`${environment.apiBaseUrl}/${path}/1`).request;
      expect(request.body).toEqual({ name: 'Name', description: '' });
    }
  });

  it('lists emptied Go fields in clearFields and keeps the others', () => {
    const go = TestBed.createComponent(GoDetailComponent).componentInstance;
    go.id = '1';
    go.editName = 'Name';
    go.editImportance = 'HIGH';
    go.save();

    const body = http.expectOne(`${environment.apiBaseUrl}/gos/1`).request.body;
    expect(body.clearFields).toEqual(['parentId', 'type', 'criticality']);
    expect(body.importance).toBe('HIGH');
    expect(body.description).toBe('');
    expect(body.category).toBe('');
  });
});
