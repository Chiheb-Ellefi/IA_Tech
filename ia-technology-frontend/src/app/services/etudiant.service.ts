import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Etudiant, EtudiantForm, KindEtudiant } from '../models/etudiant.model';
import { environment } from '../../environments/environment';

const BASE = environment.apiUrl;

/** Doctorants et mastériens : même API, seul le segment d'URL change ('doctorants' | 'masteriens'). */
@Injectable({ providedIn: 'root' })
export class EtudiantService {
  constructor(private http: HttpClient) {}

  list(kind: KindEtudiant): Observable<Etudiant[]> {
    return this.http.get<Etudiant[]>(`${BASE}/public/${kind}`);
  }
  getAdmin(kind: KindEtudiant, id: number): Observable<EtudiantForm> {
    return this.http.get<EtudiantForm>(`${BASE}/admin/${kind}/${id}`);
  }
  create(kind: KindEtudiant, body: EtudiantForm): Observable<Etudiant> {
    return this.http.post<Etudiant>(`${BASE}/admin/${kind}`, body);
  }
  update(kind: KindEtudiant, id: number, body: EtudiantForm): Observable<Etudiant> {
    return this.http.put<Etudiant>(`${BASE}/admin/${kind}/${id}`, body);
  }
  delete(kind: KindEtudiant, id: number): Observable<void> {
    return this.http.delete<void>(`${BASE}/admin/${kind}/${id}`);
  }
  uploadPhoto(file: File): Observable<{ fileName: string; fileDownloadUri: string }> {
    const fd = new FormData();
    fd.append('file', file);
    return this.http.post<{ fileName: string; fileDownloadUri: string }>(`${BASE}/files/upload`, fd);
  }
}
