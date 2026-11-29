import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Evenement } from '../models/evenement.model';
import { environment } from '../../environments/environment';

const BASE = environment.apiUrl;

@Injectable({ providedIn: 'root' })
export class EvenementService {
  constructor(private http: HttpClient) {}

  getAll(): Observable<Evenement[]> {
    return this.http.get<Evenement[]>(`${BASE}/public/evenements`);
  }
  getUpcoming(): Observable<Evenement[]> {
    return this.http.get<Evenement[]>(`${BASE}/public/evenements/a-venir`);
  }
  getById(id: number): Observable<Evenement> {
    return this.http.get<Evenement>(`${BASE}/public/evenements/${id}`);
  }
  create(e: Partial<Evenement>): Observable<Evenement> {
    return this.http.post<Evenement>(`${BASE}/admin/evenements`, e);
  }
  update(id: number, e: Partial<Evenement>): Observable<Evenement> {
    return this.http.put<Evenement>(`${BASE}/admin/evenements/${id}`, e);
  }
  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${BASE}/admin/evenements/${id}`);
  }
  upload(file: File): Observable<{ fileName: string; fileDownloadUri: string }> {
    const fd = new FormData();
    fd.append('file', file);
    return this.http.post<{ fileName: string; fileDownloadUri: string }>(`${BASE}/files/upload`, fd);
  }
}
