// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { FETCH_ALL_PAGE_SIZE, fetchAllPages } from '../shared/paging.util';
import { Go, GoCreate, GoListItem, GoPage, GoTreeNode, GoUpdate } from './go.model';

/** HTTP client for `/api/gos`: plain CRUD plus the single-node ancestor/descendant `hierarchy` read. */
@Injectable({ providedIn: 'root' })
export class GoService {
  private baseUrl = `${environment.apiBaseUrl}/gos`;

  constructor(private http: HttpClient) {}

  /** Every Go, sorted by name. */
  listAll(): Observable<GoListItem[]> {
    return fetchAllPages((page) =>
      this.http.get<GoPage>(this.baseUrl, { params: { page, size: FETCH_ALL_PAGE_SIZE, sort: 'id' } }),
    );
  }

  get(id: string): Observable<Go> {
    return this.http.get<Go>(`${this.baseUrl}/${id}`);
  }

  create(dto: GoCreate): Observable<Go> {
    return this.http.post<Go>(this.baseUrl, dto);
  }

  update(id: string, dto: GoUpdate): Observable<Go> {
    return this.http.patch<Go>(`${this.baseUrl}/${id}`, dto);
  }

  delete(id: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }

  hierarchy(id: string): Observable<GoTreeNode[]> {
    return this.http.get<GoTreeNode[]>(`${this.baseUrl}/${id}/hierarchy`);
  }
}
