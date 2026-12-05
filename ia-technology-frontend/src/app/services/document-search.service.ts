import { Injectable } from '@angular/core';
import { HttpClient, HttpEvent, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { AdminDocument, DocumentDetail, DocumentRow, LexiqueTerme, SearchResponse, Suggestion } from '../models/document.model';

const BASE = environment.searchUrl;

/** Client du moteur de recherche documentaire local (search-service). */
@Injectable({ providedIn: 'root' })
export class DocumentSearchService {

  constructor(private http: HttpClient) {}

  private params(values: Record<string, string | number | boolean | string[] | undefined>): HttpParams {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(values)) {
      for (const v of Array.isArray(value) ? value : [value]) {
        if (v !== undefined && v !== '') params = params.append(key, String(v));
      }
    }
    return params;
  }

  // ─── Consultation ───
  search(values: Record<string, any>): Observable<SearchResponse> {
    return this.http.get<SearchResponse>(`${BASE}/search`, { params: this.params(values) });
  }
  suggest(q: string): Observable<{ suggestions: Suggestion[] }> {
    return this.http.get<{ suggestions: Suggestion[] }>(`${BASE}/search/suggest`, { params: { q } });
  }
  click(requete_id: number, document_id: number): Observable<void> {
    return this.http.post<void>(`${BASE}/search/click`, { requete_id, document_id });
  }
  export(format: 'csv' | 'bibtex', values: Record<string, any>): Observable<Blob> {
    return this.http.get(`${BASE}/search/export`, { params: this.params({ ...values, format }), responseType: 'blob' });
  }
  get(id: number): Observable<DocumentDetail> {
    return this.http.get<DocumentDetail>(`${BASE}/documents/${id}`);
  }
  byFiche(ficheType: string, ficheId: number): Observable<DocumentRow[]> {
    return this.http.get<DocumentRow[]>(`${BASE}/documents/by-fiche/${encodeURIComponent(ficheType)}/${ficheId}`);
  }
  similar(id: number): Observable<DocumentRow[]> {
    return this.http.get<DocumentRow[]>(`${BASE}/documents/${id}/similar`);
  }
  fileLink(id: number): Observable<{ url: string }> {
    return this.http.get<{ url: string }>(`${BASE}/documents/${id}/file-link`);
  }
  /** Transforme un chemin signé « /api/... » renvoyé par le service en URL complète. */
  absolute(path: string): string {
    return BASE + path.replace(/^\/api/, '');
  }
  themes(): Observable<{ axes: any[]; themes: any[] }> {
    return this.http.get<{ axes: any[]; themes: any[] }>(`${BASE}/themes`);
  }
  themeMap(): Observable<{ total_documents: number; clusters: { nom: string; nombre: number; poids: number; mots_cles: string[]; evolution: { annee: number; nombre: number }[]; exemples: { id: number; titre: string; annee: number | null }[] }[] }> {
    return this.http.get<any>(`${BASE}/themes/carte`);
  }
  ask(question: string): Observable<{ reponse: string; citations: { document_id: number; titre: string; page: number | null; extrait: string }[]; avertissement: string; mode: string }> {
    return this.http.post<any>(`${BASE}/search/ask`, { question });
  }
  alerts(): Observable<{ id: number; requete: string; mode: string | null; frequence: string; cree_le: string }[]> {
    return this.http.get<any[]>(`${BASE}/alertes`);
  }
  saveAlert(requete: string, mode = ''): Observable<any> {
    return this.http.post<any>(`${BASE}/alertes`, { requete, mode: mode || null });
  }
  deleteAlert(id: number): Observable<void> {
    return this.http.delete<void>(`${BASE}/alertes/${id}`);
  }

  // ─── Chercheur (mes dépôts) ───
  myDocuments(): Observable<AdminDocument[]> {
    return this.http.get<AdminDocument[]>(`${BASE}/mes-documents`);
  }
  myDocumentGet(id: number): Observable<AdminDocument> {
    return this.http.get<AdminDocument>(`${BASE}/mes-documents/${id}`);
  }

  // ─── Administration ───
  list(statut = ''): Observable<AdminDocument[]> {
    return this.http.get<AdminDocument[]>(`${BASE}/admin/documents`, { params: this.params({ statut }) });
  }
  adminGet(id: number): Observable<AdminDocument> {
    return this.http.get<AdminDocument>(`${BASE}/admin/documents/${id}`);
  }
  upload(files: File[], type: string, ficheType = '', ficheId?: number): Observable<{ resultats: any[] }> {
    return this.http.post<{ resultats: any[] }>(`${BASE}/documents`, this.uploadForm(files, type, ficheType, ficheId));
  }
  uploadWithProgress(files: File[], type: string, ficheType = '', ficheId?: number): Observable<HttpEvent<{ resultats: any[] }>> {
    return this.http.post<{ resultats: any[] }>(`${BASE}/documents`, this.uploadForm(files, type, ficheType, ficheId), {
      reportProgress: true,
      observe: 'events'
    });
  }
  private uploadForm(files: File[], type: string, ficheType = '', ficheId?: number): FormData {
    const form = new FormData();
    files.forEach(f => form.append('files', f));
    form.append('type', type);
    if (ficheType && ficheId) {
      form.append('fiche_type', ficheType);
      form.append('fiche_id', String(ficheId));
    }
    return form;
  }
  addAnnexe(docId: number, file: File): Observable<{ id: number; nom_origine: string; taille: number }> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<any>(`${BASE}/documents/${docId}/annexes`, form);
  }
  deleteAnnexe(docId: number, annexeId: number): Observable<void> {
    return this.http.delete<void>(`${BASE}/documents/${docId}/annexes/${annexeId}`);
  }
  annexeUrl(docId: number, annexeId: number): string {
    return `${BASE}/documents/${docId}/annexes/${annexeId}`;
  }
  downloadAnnexe(docId: number, annexeId: number): Observable<Blob> {
    return this.http.get(`${BASE}/documents/${docId}/annexes/${annexeId}`, { responseType: 'blob' });
  }
  newVersion(id: number, file: File): Observable<any> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post(`${BASE}/documents/${id}/versions`, form);
  }
  patch(id: number, body: Partial<AdminDocument>): Observable<any> {
    return this.http.patch(`${BASE}/documents/${id}`, body);
  }
  publish(id: number): Observable<any> { return this.http.post(`${BASE}/documents/${id}/publish`, {}); }
  reprocess(id: number): Observable<any> { return this.http.post(`${BASE}/documents/${id}/reprocess`, {}); }
  withdraw(id: number): Observable<any> { return this.http.delete(`${BASE}/documents/${id}`); }
  batch(body: { ids: number[]; action: 'publish' | 'withdraw' | 'reprocess' | 'visibility'; visibilite?: string; attestation?: boolean }): Observable<{ ok: number[]; erreurs: { id: number; erreur: string }[] }> {
    return this.http.post<any>(`${BASE}/admin/documents/batch`, body);
  }
  fiches(type: string): Observable<{ id: number; libelle: string }[]> {
    return this.http.get<{ id: number; libelle: string }[]>(`${BASE}/admin/fiches/${type}`);
  }
  lexique(): Observable<LexiqueTerme[]> { return this.http.get<LexiqueTerme[]>(`${BASE}/admin/lexique`); }
  saveTerm(term: LexiqueTerme): Observable<any> { return this.http.post(`${BASE}/admin/lexique`, term); }
  deleteTerm(id: number): Observable<any> { return this.http.delete(`${BASE}/admin/lexique/${id}`); }
  importLexique(file: File): Observable<{ importes: number }> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<{ importes: number }>(`${BASE}/admin/lexique/import`, form);
  }
  lexiqueFromPublications(): Observable<{ crees: number }> {
    return this.http.post<{ crees: number }>(`${BASE}/admin/lexique/depuis-publications`, {});
  }
  indexStatus(): Observable<any> { return this.http.get(`${BASE}/admin/index/status`); }
  rebuild(): Observable<any> { return this.http.post(`${BASE}/admin/index/rebuild`, {}); }
  stats(): Observable<any> { return this.http.get(`${BASE}/admin/search/stats`); }
  engineSettings(): Observable<{ weights: number[]; semantic_threshold: number; rrf_k: number; semantic_model: string; recency_bonus: number; cross_encoder_model: string }> {
    return this.http.get<any>(`${BASE}/admin/engine/settings`);
  }
  saveEngineSettings(body: { weights: number[]; semantic_threshold: number; rrf_k: number; semantic_model: string; recency_bonus: number; cross_encoder_model: string }): Observable<any> {
    return this.http.put<any>(`${BASE}/admin/engine/settings`, body);
  }
}
