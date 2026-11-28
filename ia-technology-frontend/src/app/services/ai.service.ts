import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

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

  constructor(private http: HttpClient) {}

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
    });
  }

  summarizePublicationPdf(file: File): Observable<AiSummarizeResponse> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<AiSummarizeResponse>(`${AI_BASE}/summarize`, formData);
  }

  removeFromIndex(id: number): Observable<any> {
    return this.http.delete(`${AI_BASE}/index/${id}`);
  }

  getAutocompleteSuggestions(query: string): Observable<AiAutocompleteResponse> {
    return this.http.get<AiAutocompleteResponse>(`${AI_BASE}/autocomplete?q=${encodeURIComponent(query)}`);
  }
}
