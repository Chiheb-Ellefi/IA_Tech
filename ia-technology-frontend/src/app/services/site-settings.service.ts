import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Meta } from '@angular/platform-browser';
import { BehaviorSubject, Observable } from 'rxjs';
import { tap } from 'rxjs/operators';
import { environment } from '../../environments/environment';

export interface SiteSettings {
  nomLabo?: string | null; description?: string | null; logoUrl?: string | null; couleurPrincipale?: string | null;
  seoTitre?: string | null; seoDescription?: string | null; seoMotsCles?: string | null;
  contactEmail?: string | null; contactTelephone?: string | null; contactAdresse?: string | null; reseaux?: string | null;
  iaExterneActive?: boolean;
}

/** Paramètres globaux du site (§4.3.6) : identité, thème, SEO et coordonnées. */
@Injectable({ providedIn: 'root' })
export class SiteSettingsService {
  readonly settings$ = new BehaviorSubject<SiteSettings>({});

  constructor(private http: HttpClient, private meta: Meta) {}

  load(): void {
    this.http.get<SiteSettings>(`${environment.apiUrl}/public/parametres`).subscribe({
      next: s => this.apply(s),
      error: () => {}   // valeurs par défaut du site
    });
  }

  get current(): SiteSettings { return this.settings$.value; }

  get name(): string { return this.current.nomLabo || 'LIMTIC'; }

  /** Réseaux : une ligne « Nom|https://… » par réseau ; seules les adresses https sont gardées. */
  get reseaux(): { nom: string; url: string }[] {
    return (this.current.reseaux || '').split('\n').map(l => l.split('|').map(x => x.trim()))
      .filter(([nom, url]) => nom && /^https:\/\//i.test(url || '')).map(([nom, url]) => ({ nom, url }));
  }

  adminGet(): Observable<any> { return this.http.get(`${environment.apiUrl}/admin/parametres`); }

  save(value: any): Observable<any> {
    return this.http.put(`${environment.apiUrl}/admin/parametres`, value).pipe(tap(s => this.apply(s as SiteSettings)));
  }

  testEmail(): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`${environment.apiUrl}/admin/parametres/test-email`, null);
  }

  private apply(s: SiteSettings): void {
    this.settings$.next(s);
    if (s.seoDescription) this.meta.updateTag({ name: 'description', content: s.seoDescription });
    if (s.seoMotsCles) this.meta.updateTag({ name: 'keywords', content: s.seoMotsCles });
    if (s.couleurPrincipale && /^#[0-9a-f]{6}$/i.test(s.couleurPrincipale)) {
      document.documentElement.style.setProperty('--limtic-navy', s.couleurPrincipale);
    }
    document.title = document.title.replace(/LIMTIC.*$/, s.seoTitre || this.name);
  }
}
