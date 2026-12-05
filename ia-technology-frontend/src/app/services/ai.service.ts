import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

const AI_BASE = environment.aiUrl;

export interface AiSearchResult {
  publicationId: string;
  score: number;
}

export interface AiSearchResponse {
  results: AiSearchResult[];
}

export interface AiKeywordsResponse {
  keywords: string[];
}

export interface AiRecommendResponse {
  recommendedIds: string[];
}

export interface AiSummarizeResponse {
  resume: string;
}

export interface AiAutocompleteResponse {
  suggestions: string[];
}

@Injectable({ providedIn: 'root' })
export class AiService {

  constructor(private http: HttpClient, private auth: AuthService) {}

  private authHeaders(): { headers?: Record<string, string> } {
    const token = this.auth.getToken();
    return token ? { headers: { Authorization: `Bearer ${token}` } } : {};
  }

  searchSemantic(query: string): Observable<AiSearchResponse> {
    return this.http.get<AiSearchResponse>(`${AI_BASE}/search?q=${encodeURIComponent(query)}`);
  }

  extractKeywords(title: string, abstractText: string): Observable<AiKeywordsResponse> {
    return this.http.post<AiKeywordsResponse>(`${AI_BASE}/keywords`, { title, abstract: abstractText });
  }

  recommendPublications(id: number): Observable<AiRecommendResponse> {
    return this.http.get<AiRecommendResponse>(`${AI_BASE}/recommend/${id}`);
  }

  indexPublication(id: number, title: string, abstractText: string, keywords: string[]): Observable<any> {
    return this.http.post(`${AI_BASE}/index`, {
      publicationId: id.toString(),
      title,
      abstract: abstractText,
      keywords
    }, this.authHeaders());
  }

  summarizeConfig(): Observable<{ provider: 'ollama' | 'groq' | 'aucun'; modele: string | null; externe: boolean }> {
    return this.http.get<{ provider: 'ollama' | 'groq' | 'aucun'; modele: string | null; externe: boolean }>(`${AI_BASE}/summarize/config`);
  }

  /** Résumé génératif par l'IA externe : le serveur vérifie le rôle et l'activation (jeton envoyé ici seulement). */
  summarizePublicationPdf(file: File, token: string | null): Observable<AiSummarizeResponse> {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('publique', 'true');
    return this.http.post<AiSummarizeResponse>(`${AI_BASE}/summarize`, formData,
      { headers: token ? { Authorization: `Bearer ${token}` } : {} });
  }

  removeFromIndex(id: number): Observable<any> {
    return this.http.delete(`${AI_BASE}/index/${id}`, this.authHeaders());
  }
}
