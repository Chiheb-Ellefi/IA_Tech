import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { PublicationService } from '../../../services/publication.service';
import { DomaineService } from '../../../services/domaine.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { AiService } from '../../../services/ai.service';
import { Publication } from '../../../models/publication.model';
import { Domaine } from '../../../models/domaine.model';
import { LABEL_TYPE_PUB, authorsOf, doiUrl, download, matches, rankClass, toBibtex, toCsv, yearOf } from '../../../shared/public.util';

/** Liste publique des publications (cahier des charges §3.7.3) : filtres instantanés, tri, export, URL partageable. */
@Component({
  selector: 'app-list-publication',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './list-publication.component.html',
  styleUrls: ['./list-publication.component.scss']
})
export class ListPublicationComponent implements OnInit {
  readonly types = LABEL_TYPE_PUB;
  readonly authorsOf = authorsOf;
  readonly yearOf = yearOf;
  readonly rankClass = rankClass;
  readonly doiUrl = doiUrl;
  readonly pageSize = 10;

  publications: Publication[] = [];
  filtered: Publication[] = [];
  domaines: Domaine[] = [];
  years: number[] = [];
  authors: { id: number; nom: string }[] = [];
  f = { q: '', type: '', annee: '', axe: '', auteur: '', tri: 'recent' };
  page = 1;
  isLoading = true;
  failed = false;
  toDelete: Publication | null = null;

  constructor(private publicationService: PublicationService, private domaineService: DomaineService,
              public auth: AuthService, private toast: ToastService, private ai: AiService,
              private route: ActivatedRoute, private router: Router) {}

  ngOnInit(): void {
    const params = this.route.snapshot.queryParamMap;
    for (const key of Object.keys(this.f) as (keyof typeof this.f)[]) {
      this.f[key] = params.get(key) ?? this.f[key];
    }
    this.domaineService.getAll().subscribe(d => this.domaines = d);
    this.publicationService.getAll().subscribe({
      next: data => {
        this.publications = data;
        this.years = [...new Set(data.map(yearOf).filter(Boolean))].sort((a, b) => b - a);
        const authors = new Map<number, string>();
        data.forEach(p => p.chercheurs?.forEach(c => authors.set(c.id!, `${c.nom} ${c.prenom}`)));
        this.authors = [...authors].map(([id, nom]) => ({ id, nom })).sort((a, b) => a.nom.localeCompare(b.nom));
        this.isLoading = false;
        this.apply(false);
      },
      error: () => { this.isLoading = false; this.failed = true; }
    });
  }

  apply(updateUrl = true): void {
    const { q, type, annee, axe, auteur, tri } = this.f;
    this.filtered = this.publications.filter(p =>
      (!q || matches(q, p.titre, authorsOf(p), p.motsCles, p.venue)) &&
      (!type || p.type === type) &&
      (!annee || String(yearOf(p)) === annee) &&
      (!axe || String(p.domaine?.id) === axe) &&
      (!auteur || !!p.chercheurs?.some(c => String(c.id) === auteur)));
    this.filtered.sort((a, b) => tri === 'titre' ? a.titre.localeCompare(b.titre)
      : tri === 'ancien' ? yearOf(a) - yearOf(b) : yearOf(b) - yearOf(a));
    this.page = 1;
    if (updateUrl) {
      const queryParams = Object.fromEntries(Object.entries(this.f).filter(([k, v]) => v && !(k === 'tri' && v === 'recent')));
      this.router.navigate([], { relativeTo: this.route, queryParams, replaceUrl: true });
    }
  }

  reset(): void {
    this.f = { q: '', type: '', annee: '', axe: '', auteur: '', tri: 'recent' };
    this.apply();
  }

  get pages(): number { return Math.max(1, Math.ceil(this.filtered.length / this.pageSize)); }
  get visible(): Publication[] { return this.filtered.slice((this.page - 1) * this.pageSize, this.page * this.pageSize); }

  go(page: number): void {
    this.page = page;
    window.scrollTo({ top: 0 });
  }

  exportBibtex(): void { download('publications-limtic.bib', toBibtex(this.filtered), 'application/x-bibtex'); }
  exportCsv(): void { download('publications-limtic.csv', toCsv(this.filtered), 'text/csv'); }

  confirmDelete(): void {
    const id = this.toDelete?.id;
    if (!id) return;
    this.publicationService.delete(id).subscribe({
      next: () => {
        // Retrait de l'ancien index IA, sans bloquer si ce service est arrêté.
        this.ai.removeFromIndex(id).subscribe({ error: () => {} });
        this.publications = this.publications.filter(p => p.id !== id);
        this.toDelete = null;
        this.apply(false);
        this.toast.showSuccess('Publication supprimée avec succès');
      },
      error: err => {
        this.toDelete = null;
        this.toast.showError(err.error?.message || 'Erreur lors de la suppression');
      }
    });
  }
}
