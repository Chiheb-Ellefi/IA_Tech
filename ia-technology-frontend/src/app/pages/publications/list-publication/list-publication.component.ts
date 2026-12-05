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

  /** Mode gestion seulement : toutes les publications, filtrées dans le navigateur. */
  publications: Publication[] = [];
  filtered: Publication[] = [];
  /** Mode public : page courante renvoyée par le serveur et nombre total de résultats. */
  total = 0;
  private qTimer?: ReturnType<typeof setTimeout>;
  private requestId = 0;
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
    this.gestion = this.router.url.startsWith('/admin') && this.auth.isAdmin();
    // L'URL fait foi : un clic sur « Publications » dans le menu efface aussi les filtres.
    this.route.queryParamMap.subscribe(params => {
      const f = { q: '', type: '', annee: '', axe: '', auteur: '', tri: 'recent' };
      for (const key of Object.keys(f) as (keyof typeof f)[]) {
        f[key] = params.get(key) ?? f[key];
      }
      this.f = f;
      if (this.gestion) {
        if (!this.isLoading) this.apply(false);
      } else {
        this.page = 1;
        this.load();
      }
    });
    this.domaineService.getAll().subscribe(d => this.domaines = d);
    if (!this.gestion) {
      this.publicationService.facettes().subscribe({
        next: f => { this.years = f.annees; this.authors = f.auteurs; },
        error: () => {}
      });
      return;   // la première page est chargée par l'abonnement aux paramètres d'URL
    }
    this.publicationService.adminList().subscribe({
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

  private serverFilters(page: number, taille: number): Record<string, string | number | number[]> {
    const { q, type, annee, axe, auteur, tri } = this.f;
    const ia = this.iaIds && q === this.iaQuery ? this.iaIds : null;
    return { q: ia ? '' : q.trim(), type, annee, axe, auteur, tri, page: page - 1, taille, ...(ia ? { ids: ia.length ? ia : [0] } : {}) };
  }

  /** Mode public : une page de résultats demandée au serveur (§5.2.1). */
  load(): void {
    const id = ++this.requestId;
    this.isLoading = true;
    this.failed = false;
    this.publicationService.page(this.serverFilters(this.page, this.pageSize)).subscribe({
      next: r => {
        if (id !== this.requestId) return;   // une réponse plus récente est attendue
        const ia = this.iaIds && this.f.q === this.iaQuery ? this.iaIds : null;
        this.filtered = ia && this.f.tri === 'recent' ? r.contenu.sort((a, b) => ia.indexOf(a.id!) - ia.indexOf(b.id!)) : r.contenu;
        this.total = r.total;
        this.isLoading = false;
      },
      error: () => { if (id === this.requestId) { this.isLoading = false; this.failed = true; } }
    });
  }

  /** La saisie libre attend une courte pause avant d'interroger le serveur. */
  qChanged(): void {
    clearTimeout(this.qTimer);
    this.qTimer = setTimeout(() => this.apply(), this.gestion ? 0 : 300);
  }

  apply(updateUrl = true): void {
    const { q, type, annee, axe, auteur, tri } = this.f;
    if (this.iaIds && q !== this.iaQuery) this.iaIds = null;
    if (!this.gestion) {
      this.page = 1;
      if (updateUrl) this.updateUrl(); else this.load();
      return;
    }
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
    if (updateUrl) this.updateUrl();
  }

  private updateUrl(): void {
    const queryParams = Object.fromEntries(Object.entries(this.f).filter(([k, v]) => v && !(k === 'tri' && v === 'recent')));
    this.router.navigate([], { relativeTo: this.route, queryParams, replaceUrl: true });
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
        this.page = 1;
        if (this.gestion) this.apply(false); else this.load();
      },
      error: () => {
        this.iaLoading = false;
        this.iaError = 'La recherche IA ne répond pas (service ai-service arrêté ou en cours de démarrage).';
      }
    });
  }

  exitIa(): void {
    this.iaIds = null;
    this.page = 1;
    if (this.gestion) this.apply(false); else this.load();
  }

  reset(): void {
    this.iaIds = null;
    this.iaError = '';
    this.f = { q: '', type: '', annee: '', axe: '', auteur: '', tri: 'recent' };
    this.apply();
  }

  get count(): number { return this.gestion ? this.filtered.length : this.total; }
  get pages(): number { return Math.max(1, Math.ceil(this.count / this.pageSize)); }
  get visible(): Publication[] {
    return this.gestion ? this.filtered.slice((this.page - 1) * this.pageSize, this.page * this.pageSize) : this.filtered;
  }

  go(page: number): void {
    this.page = page;
    if (!this.gestion) this.load();
    window.scrollTo({ top: 0 });
  }

  /** Exporte tous les résultats filtrés (1 000 au plus), pas seulement la page affichée. */
  private exportAll(save: (list: Publication[]) => void): void {
    if (this.gestion) { save(this.filtered); return; }
    this.publicationService.page(this.serverFilters(1, 1000)).subscribe({
      next: r => save(r.contenu),
      error: () => this.toast.showError("Export impossible pour le moment")
    });
  }

  exportBibtex(): void { this.exportAll(l => download('publications-limtic.bib', toBibtex(l), 'application/x-bibtex')); }
  exportCsv(): void { this.exportAll(l => download('publications-limtic.csv', toCsv(l), 'text/csv')); }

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
        if (this.gestion) this.apply(false); else this.load();
        this.toast.showSuccess('Publication supprimée avec succès');
      },
      error: err => {
        this.toDelete = null;
        this.toast.showError(err.error?.message || 'Erreur lors de la suppression');
      }
    });
  }
}
