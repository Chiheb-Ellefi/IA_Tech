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
  /** Vrai sur /admin/publications : brouillons et soumissions visibles, avec leur statut. */
  gestion = false;
  /** Résultats de la recherche par le sens : identifiants classés par proximité, ou null en mode normal. */
  iaIds: number[] | null = null;
  iaQuery = '';
  iaLoading = false;
  iaError = '';
  toDelete: Publication | null = null;

  constructor(private publicationService: PublicationService, private domaineService: DomaineService,
              public auth: AuthService, private toast: ToastService, private ai: AiService,
              private route: ActivatedRoute, private router: Router) {}

  ngOnInit(): void {
    // L'URL fait foi : un clic sur « Publications » dans le menu efface aussi les filtres.
    this.route.queryParamMap.subscribe(params => {
      const f = { q: '', type: '', annee: '', axe: '', auteur: '', tri: 'recent' };
      for (const key of Object.keys(f) as (keyof typeof f)[]) {
        f[key] = params.get(key) ?? f[key];
      }
      this.f = f;
      if (!this.isLoading) this.apply(false);
    });
    this.domaineService.getAll().subscribe(d => this.domaines = d);
    this.gestion = this.router.url.startsWith('/admin') && this.auth.isAdmin();
    (this.gestion ? this.publicationService.adminList() : this.publicationService.getAll()).subscribe({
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
    if (this.iaIds && q !== this.iaQuery) this.iaIds = null;
    const ia = this.iaIds;
    this.filtered = this.publications.filter(p =>
      (ia ? ia.includes(p.id!) : !q || matches(q, p.titre, authorsOf(p), p.motsCles, p.venue)) &&
      (!type || p.type === type) &&
      (!annee || String(yearOf(p)) === annee) &&
      (!axe || String(p.domaine?.id) === axe) &&
      (!auteur || !!p.chercheurs?.some(c => String(c.id) === auteur)));
    // En mode IA, l'ordre par défaut est celui de la proximité de sens.
    this.filtered.sort((a, b) => ia && tri === 'recent' ? ia.indexOf(a.id!) - ia.indexOf(b.id!) : tri === 'titre' ? a.titre.localeCompare(b.titre)
      : tri === 'ancien' ? yearOf(a) - yearOf(b) : yearOf(b) - yearOf(a));
    this.page = 1;
    if (updateUrl) {
      const queryParams = Object.fromEntries(Object.entries(this.f).filter(([k, v]) => v && !(k === 'tri' && v === 'recent')));
      this.router.navigate([], { relativeTo: this.route, queryParams, replaceUrl: true });
    }
  }

  searchByMeaning(): void {
    const q = this.f.q.trim();
    if (!q || this.iaLoading) return;
    this.iaLoading = true;
    this.iaError = '';
    this.ai.searchSemantic(q).subscribe({
      next: data => {
        this.iaLoading = false;
        if (this.f.q.trim() !== q) return;   // la saisie a changé entre-temps
        this.iaIds = (data.results ?? []).map(r => Number(r.publicationId));
        this.iaQuery = this.f.q;
        this.apply(false);
      },
      error: () => {
        this.iaLoading = false;
        this.iaError = 'La recherche IA ne répond pas (service ai-service arrêté ou en cours de démarrage).';
      }
    });
  }

  exitIa(): void {
    this.iaIds = null;
    this.apply(false);
  }

  reset(): void {
    this.iaIds = null;
    this.iaError = '';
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

  /** Étape suivante du workflow : brouillon → soumis → publié. */
  advance(p: Publication): void {
    const next = p.statut === 'BROUILLON' ? 'SOUMIS' : 'PUBLIE';
    this.publicationService.setStatut(p.id!, next).subscribe({
      next: () => {
        p.statut = next;
        if (next === 'PUBLIE') {
          this.ai.indexPublication(p.id!, p.titre, p.resume || '', p.motsCles ? p.motsCles.split(', ') : [])
            .subscribe({ error: () => {} });
        }
        this.toast.showSuccess(next === 'PUBLIE' ? 'Publication publiée' : 'Publication soumise à validation');
      },
      error: err => this.toast.showError(err.error?.message || 'Changement de statut impossible')
    });
  }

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
