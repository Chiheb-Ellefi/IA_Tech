import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ImportResult, MembreAdmin } from '../models/admin.model';
import { environment } from '../../environments/environment';

const BASE = environment.apiUrl;

export type ImportType = 'membres' | 'publications' | 'theses' | 'masters' | 'evenements';

@Injectable({ providedIn: 'root' })
export class AdminService {
  constructor(private http: HttpClient) {}

  membres(): Observable<MembreAdmin[]> {
    return this.http.get<MembreAdmin[]>(`${BASE}/admin/membres`);
  }

  /** CSV de tous les membres (avec CIN) : le JWT doit partir dans l'en-tête, donc on passe par HttpClient. */
  exportMembres(): Observable<Blob> {
    return this.http.get(`${BASE}/admin/membres/export`, { responseType: 'blob' });
  }

  importCsv(type: ImportType, file: File): Observable<ImportResult> {
    const fd = new FormData();
    fd.append('file', file);
    return this.http.post<ImportResult>(`${BASE}/admin/import/${type}`, fd);
  }
}
