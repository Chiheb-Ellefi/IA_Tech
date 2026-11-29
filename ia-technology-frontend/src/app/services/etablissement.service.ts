import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Etablissement } from '../models/etablissement.model';
import { environment } from '../../environments/environment';

const BASE = environment.apiUrl;

@Injectable({ providedIn: 'root' })
export class EtablissementService {
  constructor(private http: HttpClient) {}

  getAll(): Observable<Etablissement[]> {
    return this.http.get<Etablissement[]>(`${BASE}/public/etablissements`);
  }
  create(e: Etablissement): Observable<Etablissement> {
    return this.http.post<Etablissement>(`${BASE}/admin/etablissements`, e);
  }
  update(id: number, e: Etablissement): Observable<Etablissement> {
    return this.http.put<Etablissement>(`${BASE}/admin/etablissements/${id}`, e);
  }
  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${BASE}/admin/etablissements/${id}`);
  }
}
