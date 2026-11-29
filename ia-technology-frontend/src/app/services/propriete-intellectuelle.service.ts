import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Brevet, Habilitation, ObtentionVegetale } from '../models/rapport.model';

const BASE = `${environment.apiUrl}/admin/report`;

@Injectable({ providedIn: 'root' })
export class ProprieteIntellectuelleService {
  constructor(private http: HttpClient) {}

  // Brevets
  getBrevets(): Observable<Brevet[]> {
    return this.http.get<Brevet[]>(`${BASE}/brevets`);
  }
  createBrevet(dto: Brevet): Observable<Brevet> {
    return this.http.post<Brevet>(`${BASE}/brevets`, dto);
  }
  updateBrevet(id: number, dto: Brevet): Observable<Brevet> {
    return this.http.put<Brevet>(`${BASE}/brevets/${id}`, dto);
  }
  deleteBrevet(id: number): Observable<void> {
    return this.http.delete<void>(`${BASE}/brevets/${id}`);
  }

  // Obtentions végétales
  getObtentions(): Observable<ObtentionVegetale[]> {
    return this.http.get<ObtentionVegetale[]>(`${BASE}/obtentions-vegetales`);
  }
  createObtention(dto: ObtentionVegetale): Observable<ObtentionVegetale> {
    return this.http.post<ObtentionVegetale>(`${BASE}/obtentions-vegetales`, dto);
  }
  updateObtention(id: number, dto: ObtentionVegetale): Observable<ObtentionVegetale> {
    return this.http.put<ObtentionVegetale>(`${BASE}/obtentions-vegetales/${id}`, dto);
  }
  deleteObtention(id: number): Observable<void> {
    return this.http.delete<void>(`${BASE}/obtentions-vegetales/${id}`);
  }

  // Habilitations
  getHabilitations(): Observable<Habilitation[]> {
    return this.http.get<Habilitation[]>(`${BASE}/habilitations`);
  }
  createHabilitation(dto: Habilitation): Observable<Habilitation> {
    return this.http.post<Habilitation>(`${BASE}/habilitations`, dto);
  }
  updateHabilitation(id: number, dto: Habilitation): Observable<Habilitation> {
    return this.http.put<Habilitation>(`${BASE}/habilitations/${id}`, dto);
  }
  deleteHabilitation(id: number): Observable<void> {
    return this.http.delete<void>(`${BASE}/habilitations/${id}`);
  }
}
