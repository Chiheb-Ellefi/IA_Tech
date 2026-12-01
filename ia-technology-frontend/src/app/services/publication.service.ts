import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Publication, TypePublication } from '../models/publication.model';
import { environment } from '../../environments/environment';

const BASE = environment.apiUrl;

@Injectable({ providedIn: 'root' })
export class PublicationService {

  constructor(private http: HttpClient) {}

  // ─── Public ─────────────────────────────────────────────────────────────

  getAll(): Observable<Publication[]> {
    return this.http.get<Publication[]>(`${BASE}/public/publications`);
  }

  /** Pagination et filtres côté serveur (§5.2.1). */
  page(filters: Record<string, string | number | number[]>): Observable<{ contenu: Publication[]; total: number }> {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(filters)) {
      if (value === '' || value === null || value === undefined) continue;
      params = params.set(key, Array.isArray(value) ? value.join(',') : String(value));
    }
    return this.http.get<{ contenu: Publication[]; total: number }>(`${BASE}/public/publications/page`, { params });
  }

  facettes(): Observable<{ annees: number[]; auteurs: { id: number; nom: string }[] }> {
    return this.http.get<{ annees: number[]; auteurs: { id: number; nom: string }[] }>(`${BASE}/public/publications/facettes`);
  }

  getById(id: number): Observable<Publication> {
    return this.http.get<Publication>(`${BASE}/public/publications/${id}`);
  }

  search(motCle: string): Observable<Publication[]> {
    const params = new HttpParams().set('motCle', motCle);
    return this.http.get<Publication[]>(`${BASE}/public/publications/search`, { params });
  }



  getByDomaine(domaineId: number): Observable<Publication[]> {
    return this.http.get<Publication[]>(`${BASE}/public/publications/domaine/${domaineId}`);
  }

  getByType(type: TypePublication): Observable<Publication[]> {
    return this.http.get<Publication[]>(`${BASE}/public/publications/type/${type}`);
  }

  // ─── User+ ──────────────────────────────────────────────────────────────

  getByChercheur(chercheurId: number): Observable<Publication[]> {
    return this.http.get<Publication[]>(`${BASE}/user/publications/chercheur/${chercheurId}`);
  }

  // ─── Admin ──────────────────────────────────────────────────────────────

  uploadFile(file: File): Observable<{fileName: string, fileDownloadUri: string}> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<{fileName: string, fileDownloadUri: string}>(`${BASE}/files/upload`, formData);
  }

  adminList(): Observable<Publication[]> {
    return this.http.get<Publication[]>(`${BASE}/admin/publications`);
  }

  adminGet(id: number): Observable<Publication> {
    return this.http.get<Publication>(`${BASE}/admin/publications/${id}`);
  }

  setStatut(id: number, valeur: string): Observable<Publication> {
    return this.http.put<Publication>(`${BASE}/admin/publications/${id}/statut`, null, { params: { valeur } });
  }

  create(data: Publication): Observable<Publication> {
    return this.http.post<Publication>(`${BASE}/admin/publications`, data);
  }

  update(id: number, data: Publication): Observable<Publication> {
    return this.http.put<Publication>(`${BASE}/admin/publications/${id}`, data);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${BASE}/admin/publications/${id}`);
  }
}
