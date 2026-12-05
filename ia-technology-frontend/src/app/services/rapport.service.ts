import { switchMap } from 'rxjs/operators';
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  Campagne,
  LigneBudget,
  RapportVersion,
  RegleRapport,
  ReportChecks,
  ReportPreview,
  ReportSummary,
  StatutCampagne,
  StructureIdentite,
  TexteRapport
} from '../models/rapport.model';

const BASE = `${environment.apiUrl}/admin/report`;

@Injectable({ providedIn: 'root' })
export class RapportService {
  constructor(private http: HttpClient) {}

  // F1 Identité
  getIdentite(): Observable<StructureIdentite> {
    return this.http.get<StructureIdentite>(`${BASE}/identite`);
  }
  updateIdentite(dto: StructureIdentite): Observable<StructureIdentite> {
    return this.http.put<StructureIdentite>(`${BASE}/identite`, dto);
  }

  // Campagnes
  getCampagnes(): Observable<Campagne[]> {
    return this.http.get<Campagne[]>(`${BASE}/campagnes`);
  }
  getCampagneByAnnee(annee: number): Observable<Campagne> {
    return this.http.get<Campagne>(`${BASE}/campagnes/annee/${annee}`);
  }
  createCampagne(annee: number): Observable<Campagne> {
    return this.http.post<Campagne>(`${BASE}/campagnes`, { annee });
  }
  updateCampagneStatus(annee: number, statut: StatutCampagne): Observable<Campagne> {
    return this.http.patch<Campagne>(`${BASE}/campagnes/${annee}/status`, { statut });
  }

  // F2 Résumé
  getTexte(campagneId: number): Observable<TexteRapport> {
    return this.http.get<TexteRapport>(`${BASE}/campagnes/${campagneId}/texte`);
  }
  updateTexte(campagneId: number, dto: TexteRapport): Observable<TexteRapport> {
    return this.http.put<TexteRapport>(`${BASE}/campagnes/${campagneId}/texte`, dto);
  }
  getBilanProposition(annee: number): Observable<{ bilanGlobal: string }> {
    return this.http.get<{ bilanGlobal: string }>(`${BASE}/${annee}/bilan-proposition`);
  }

  // Budget
  getBudget(campagneId: number): Observable<LigneBudget[]> {
    return this.http.get<LigneBudget[]>(`${BASE}/campagnes/${campagneId}/budget`);
  }
  upsertBudgetLigne(campagneId: number, dto: LigneBudget): Observable<LigneBudget> {
    return this.http.put<LigneBudget>(`${BASE}/campagnes/${campagneId}/budget`, dto);
  }
  deleteBudgetLigne(ligneId: number): Observable<void> {
    return this.http.delete<void>(`${BASE}/budget/${ligneId}`);
  }

  // Règles
  getRegles(): Observable<RegleRapport[]> {
    return this.http.get<RegleRapport[]>(`${BASE}/regles`);
  }
  updateRegle(cle: string, valeur: string): Observable<RegleRapport> {
    return this.http.put<RegleRapport>(`${BASE}/regles/${cle}`, { valeur });
  }

  // Calculs, contrôles, aperçu
  getSummary(annee: number): Observable<ReportSummary> {
    return this.http.get<ReportSummary>(`${BASE}/${annee}/summary`);
  }
  getChecks(annee: number): Observable<ReportChecks> {
    return this.http.get<ReportChecks>(`${BASE}/${annee}/checks`);
  }
  getPreview(annee: number, withCin = false): Observable<ReportPreview> {
    return this.http.get<ReportPreview>(`${BASE}/${annee}/preview`, {
      params: new HttpParams().set('withCin', String(withCin))
    });
  }

  // Génération & téléchargement (JWT via HttpInterceptor, blob)
  generate(annee: number, format: 'docx' | 'pdf' | 'xlsx', isFinal: boolean, withCin: boolean): Observable<RapportVersion> {
    const params = new HttpParams()
      .set('format', format)
      .set('final', String(isFinal))
      .set('withCin', String(withCin));
    return this.http.post<RapportVersion>(`${BASE}/${annee}/generate`, null, { params });
  }
  getVersions(annee: number): Observable<RapportVersion[]> {
    return this.http.get<RapportVersion[]>(`${BASE}/${annee}/versions`);
  }
  getDownloads(annee: number): Observable<Array<{
    id: number; rapportId: number; version: number; nomFichier: string;
    utilisateur: string; format: string; telechargeLe: string; ip: string | null;
  }>> {
    return this.http.get<any[]>(`${BASE}/${annee}/downloads`);
  }
  downloadVersionBlob(versionId: number, format?: 'docx' | 'pdf' | 'xlsx' | 'zip'): Observable<Blob> {
    let params = new HttpParams();
    if (format) params = params.set('format', format);
    // RA-24 : on demande d'abord un lien signé à durée limitée, puis on le télécharge.
    return this.http.post<{ url: string }>(`${BASE}/files/${versionId}/link`, null, { params }).pipe(
      switchMap(link => this.http.get(`${environment.apiUrl}${link.url}`, { responseType: 'blob' }))
    );
  }
  downloadTableCsvBlob(annee: number, code: string, withCin = false): Observable<Blob> {
    return this.http.get(`${BASE}/${annee}/tables/${code}.csv`, {
      params: new HttpParams().set('withCin', String(withCin)),
      responseType: 'blob'
    });
  }
}
