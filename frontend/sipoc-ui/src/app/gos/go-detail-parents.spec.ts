// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { environment } from '../../environments/environment';
import { GoDetailComponent } from './go-detail.component';

describe('GoDetailComponent parent options', () => {
  it('leaves out the Go itself and its descendants', () => {
    TestBed.configureTestingModule({ imports: [GoDetailComponent], providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([]), provideTranslateService()] });
    const http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(GoDetailComponent);
    fixture.componentRef.setInput('id', 'b');
    fixture.detectChanges();

    const node = (id: string, children: unknown[] = []) => ({ id, name: id, description: null, category: null, children });
    http.expectOne(`${environment.apiBaseUrl}/gos/b`).flush({ id: 'b', name: 'b', parentId: null, customProperties: [], lipokUsages: [] });
    http.expectOne(`${environment.apiBaseUrl}/gos/b/hierarchy`).flush([node('a', [node('b', [node('c', [node('d')])]), node('e')])]);

    fixture.componentInstance.startEdit();
    const content = ['a', 'b', 'c', 'd', 'e', 'f'].map((id) => ({ id, name: id }));
    http
      .match((r) => r.url === `${environment.apiBaseUrl}/gos`)
      .forEach((r) => r.flush({ content, number: 0, totalPages: 1 }));

    expect(fixture.componentInstance.selectableParents().map((g) => g.id)).toEqual(['a', 'e', 'f']);
  });
});
