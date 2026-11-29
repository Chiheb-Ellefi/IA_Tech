import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Projet } from '../models/rapport.model';

const BASE = `${environment.apiUrl}/admin/report/projets`;

@Injectable({ providedIn: 'root' })
export class ProjetRapportService {
  constructor(private http: HttpClient) {}

  getAll(): Observable<Projet[]> {
    return this.http.get<Projet[]>(BASE);
  }
  create(dto: Projet): Observable<Projet> {
    return this.http.post<Projet>(BASE, dto);
  }
  update(id: number, dto: Projet): Observable<Projet> {
    return this.http.put<Projet>(`${BASE}/${id}`, dto);
  }
  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${BASE}/${id}`);
  }
}
