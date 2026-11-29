import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Convention } from '../models/rapport.model';

const BASE = `${environment.apiUrl}/admin/report/conventions`;

@Injectable({ providedIn: 'root' })
export class ConventionService {
  constructor(private http: HttpClient) {}

  getAll(): Observable<Convention[]> {
    return this.http.get<Convention[]>(BASE);
  }
  create(dto: Convention): Observable<Convention> {
    return this.http.post<Convention>(BASE, dto);
  }
  update(id: number, dto: Convention): Observable<Convention> {
    return this.http.put<Convention>(`${BASE}/${id}`, dto);
  }
  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${BASE}/${id}`);
  }
}
