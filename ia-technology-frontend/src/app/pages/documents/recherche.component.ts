import { Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Params, Router, RouterLink } from '@angular/router';
import { Subject, Subscription, of } from 'rxjs';
import { catchError, debounceTime, switchMap } from 'rxjs/operators';
import { DocumentSearchService } from '../../services/document-search.service';
import { AuthService } from '../../services/auth.service';
import { DocumentRow, SearchResponse, Suggestion, TYPES_DOCUMENT } from '../../models/document.model';

const FACETS: [string, string][] = [['type', 'Type'], ['annee', 'Année'], ['axe', 'Axe de recherche'], ['langue', 'Langue'],
  ['auteur', 'Auteur'], ['directeur', 'Directeur / encadrant'], ['classement', 'Classement']];

/** Page de recherche publique. L'URL reprend la requête, le mode et les filtres (partageable). */
@Component({
  selector: 'app-recherche',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './recherche.component.html',
  styleUrls: ['./documents.scss']
})
export class RechercheComponent implements OnInit, OnDestroy {
  readonly facets = FACETS;
  readonly types = TYPES_DOCUMENT;
  q = '';
  mode = '';
  tri = 'pertinence';
  taille = 10;
  page = 1;
  filtres: Record<string, string[]> = {};
  response: SearchResponse | null = null;
  suggestions: Suggestion[] = [];
  loading = false;
  indisponible = false;
  filtresOuverts = window.innerWidth > 900;
  askQuestion = '';
  askLoading = false;
  askResult: { reponse: string; citations: { document_id: number; titre: string; page: number | null; extrait: string }[]; avertissement: string; mode: string } | null = null;
  alertes: { id: number; requete: string; mode: string | null; frequence: string }[] = [];
  alerteMsg = '';

  private typing = new Subject<string>();
  private searching = new Subject<Record<string, any>>();
  private subs = new Subscription();

  constructor(private service: DocumentSearchService, private route: ActivatedRoute, private router: Router, public auth: AuthService) {}

  ngOnInit(): void {
    if (this.auth.isLoggedIn()) this.loadAlerts();
    this.subs.add(this.typing.pipe(
      debounceTime(150),
      switchMap(q => q.length < 2 ? of({ suggestions: [] }) : this.service.suggest(q).pipe(catchError(() => of({ suggestions: [] }))))
    ).subscribe(r => this.suggestions = r.suggestions));

    this.subs.add(this.searching.pipe(
      switchMap(v => this.service.search(v).pipe(catchError(() => of(null))))
    ).subscribe(r => {
      this.response = r;
      this.indisponible = !r;
      this.loading = false;
    }));

    this.subs.add(this.route.queryParamMap.subscribe(p => {
      this.q = p.get('q') ?? '';
      this.mode = p.get('mode') ?? '';
      this.tri = p.get('tri') ?? 'pertinence';
      this.taille = Number(p.get('taille')) || 10;
      this.page = Number(p.get('page')) || 1;
      this.filtres = {};
      FACETS.forEach(([key]) => { if (p.getAll(key).length) this.filtres[key] = p.getAll(key); });
      this.suggestions = [];
      this.loading = true;
      this.searching.next({ ...this.criteria(), page: this.page, taille: this.taille, tri: this.tri });
    }));
  }

  ngOnDestroy(): void { this.subs.unsubscribe(); }

  private criteria(): Record<string, any> {
    return { q: this.q, mode: this.mode, ...this.filtres };
  }

  onType(value: string): void { this.typing.next(value); }

  go(extra: Params = {}, resetPage = true): void {
    if (resetPage) this.page = 1;
    this.suggestions = [];
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: {
        ...this.criteria(), q: this.q || null, mode: this.mode || null,
        tri: this.tri === 'pertinence' ? null : this.tri,
        taille: this.taille === 10 ? null : this.taille,
        page: this.page === 1 ? null : this.page, ...extra
      }
    });
  }

  choose(text: string): void { this.q = `"${text.replace(/"/g, ' ')}"`; this.go(); }

  toggle(key: string, value: string): void {
    const values = this.filtres[key] ?? [];
    this.filtres[key] = values.includes(value) ? values.filter(v => v !== value) : [...values, value];
    if (!this.filtres[key].length) delete this.filtres[key];
    this.go();
  }

  checked(key: string, value: string): boolean { return !!this.filtres[key]?.includes(value); }
  goPage(page: number): void { this.page = page; this.go({}, false); }
  get pages(): number { return this.response ? Math.max(1, Math.ceil(this.response.total / this.response.taille)) : 1; }

  authors(d: DocumentRow): string { return d.auteurs.map(a => a.nom).join(', '); }

  clicked(d: DocumentRow): void {
    if (this.response?.requete_id) this.service.click(this.response.requete_id, d.id).subscribe();
  }

  download(d: DocumentRow): void {
    this.service.fileLink(d.id).subscribe(r => window.location.assign(this.service.absolute(r.url)));
  }

  export(format: 'csv' | 'bibtex'): void {
    this.service.export(format, this.criteria()).subscribe(blob => {
      const link = document.createElement('a');
      link.href = URL.createObjectURL(blob);
      link.download = format === 'csv' ? 'resultats.csv' : 'resultats.bib';
      link.click();
      URL.revokeObjectURL(link.href);
    });
  }

  ask(): void {
    const q = this.askQuestion.trim();
    if (q.length < 3) return;
    this.askLoading = true;
    this.service.ask(q).subscribe({
      next: r => { this.askResult = r; this.askLoading = false; },
      error: () => { this.askLoading = false; }
    });
  }

  loadAlerts(): void {
    this.service.alerts().subscribe({ next: a => this.alertes = a, error: () => {} });
  }

  saveAlert(): void {
    const q = this.q.trim();
    if (q.length < 2) return;
    this.service.saveAlert(q, this.mode).subscribe({
      next: () => { this.alerteMsg = `Alerte enregistrée pour « ${q} ».`; this.loadAlerts(); },
      error: () => {}
    });
  }

  removeAlert(id: number): void {
    this.service.deleteAlert(id).subscribe({ next: () => this.loadAlerts(), error: () => {} });
  }
}
