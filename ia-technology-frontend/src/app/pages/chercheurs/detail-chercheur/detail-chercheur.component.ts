import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { ChercheurService } from '../../../services/chercheur.service';
import { PublicationService } from '../../../services/publication.service';
import { DocumentSearchService } from '../../../services/document-search.service';
import { DocumentRow } from '../../../models/document.model';
import { EtudiantService } from '../../../services/etudiant.service';
import { AuthService } from '../../../services/auth.service';
import { Chercheur } from '../../../models/chercheur.model';
import { Publication } from '../../../models/publication.model';
import { Etudiant } from '../../../models/etudiant.model';
import { LABEL_STATUT_ETUDIANT } from '../../../models/referentiels';
import { LABEL_TYPE_PUB, authorsOf, doiUrl, rankClass, yearOf } from '../../../shared/public.util';

type Tab = 'profil' | 'publications' | 'encadrements' | 'documents';

/** Page personnelle d'un chercheur (cahier des charges §3.3.2). */
@Component({
  selector: 'app-detail-chercheur',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './detail-chercheur.component.html',
  styleUrls: ['./detail-chercheur.component.scss']
})
export class DetailChercheurComponent implements OnInit {
  readonly types = LABEL_TYPE_PUB;
  readonly statuts = LABEL_STATUT_ETUDIANT;
  readonly authorsOf = authorsOf;
  readonly yearOf = yearOf;
  readonly rankClass = rankClass;
  readonly doiUrl = doiUrl;

  chercheur: Chercheur | null = null;
  publications: Publication[] = [];
  doctorants: Etudiant[] = [];
  masteriens: Etudiant[] = [];
  tab: Tab = 'publications';
  type = '';
  annee = '';
  isLoading = true;
  pubsError = false;
  teamError = false;
  documents: DocumentRow[] = [];
  documentsError = false;

  constructor(private route: ActivatedRoute, private chercheurService: ChercheurService,
              private publicationService: PublicationService, private etudiants: EtudiantService,
              public auth: AuthService, private search: DocumentSearchService) {}

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.chercheurService.getById(id).subscribe({
      next: c => { this.chercheur = c; this.isLoading = false; this.loadDocuments(c); },
      error: () => this.isLoading = false
    });
    this.publicationService.getAll().pipe(catchError(() => { this.pubsError = true; return of([] as Publication[]); })).subscribe(all =>
      this.publications = all.filter(p => p.chercheurs?.some(c => c.id === id)).sort((a, b) => yearOf(b) - yearOf(a)));
    this.etudiants.list('doctorants').pipe(catchError(() => { this.teamError = true; return of([] as Etudiant[]); })).subscribe(all =>
      this.doctorants = all.filter(e => e.directeurs?.some(c => c.id === id)));
    this.etudiants.list('masteriens').pipe(catchError(() => { this.teamError = true; return of([] as Etudiant[]); })).subscribe(all =>
      this.masteriens = all.filter(e => e.encadrants?.some(c => c.id === id)));
  }

  /**
   * Documents du chercheur, comme auteur ou comme encadrant (cahier §33.1).
   * Le moteur n'envoie que ceux que le visiteur a le droit de voir.
   */
  private loadDocuments(c: Chercheur): void {
    const name = `${c.prenom} ${c.nom}`;
    const query = (key: string) => this.search.search({ [key]: name, taille: 50, tri: 'annee' });
    forkJoin([query('auteur'), query('directeur')]).subscribe({
      next: responses => {
        const unique = new Map<number, DocumentRow>();
        // Le filtre par nom est partiel : on ne garde que les documents rattachés à cet identifiant.
        responses.flatMap(r => r.resultats)
          .filter(d => d.auteurs.some(a => a.chercheur_id === c.id))
          .forEach(d => unique.set(d.id, d));
        this.documents = [...unique.values()];
      },
      error: () => this.documentsError = true
    });
  }

  /** Total des citations saisies, indice h et indice i10 (style Google Scholar, p. 57). */
  get citations(): { total: number; h: number; i10: number } {
    const counts = this.publications.map(p => p.citations || 0).sort((a, b) => b - a);
    return {
      total: counts.reduce((a, b) => a + b, 0),
      h: counts.filter((c, i) => c >= i + 1).length,
      i10: counts.filter(c => c >= 10).length
    };
  }

  get scholarHistogram(): { year: number; value: number; pct: number; label: string }[] {
    const byYear = new Map<number, { cit: number; pubs: number }>();
    for (const p of this.publications) {
      const y = yearOf(p);
      if (!y) continue;
      const cur = byYear.get(y) ?? { cit: 0, pubs: 0 };
      cur.cit += p.citations || 0;
      cur.pubs += 1;
      byYear.set(y, cur);
    }
    const useCitations = this.citations.total > 0;
    const entries = [...byYear.entries()].sort((a, b) => a[0] - b[0]).slice(-8);
    const max = Math.max(1, ...entries.map(([, v]) => (useCitations ? v.cit : v.pubs)));
    return entries.map(([year, v]) => {
      const value = useCitations ? v.cit : v.pubs;
      return { year, value, pct: Math.round((value / max) * 100), label: useCitations ? 'citations' : 'publications' };
    });
  }

  get coauthors(): { id: number; nom: string; grade?: string; count: number }[] {
    const meId = this.chercheur?.id;
    const map = new Map<number, { id: number; nom: string; grade?: string; count: number }>();
    for (const p of this.publications) {
      for (const c of p.chercheurs || []) {
        if (!c.id || c.id === meId) continue;
        const cur = map.get(c.id) ?? { id: c.id, nom: `${c.prenom} ${c.nom}`, grade: c.grade, count: 0 };
        cur.count += 1;
        map.set(c.id, cur);
      }
    }
    return [...map.values()].sort((a, b) => b.count - a.count).slice(0, 8);
  }

  get years(): number[] { return [...new Set(this.publications.map(yearOf).filter(Boolean))]; }
  get usedTypes(): string[] { return [...new Set(this.publications.map(p => p.type))]; }
  get filtered(): Publication[] {
    return this.publications.filter(p => (!this.type || p.type === this.type) && (!this.annee || String(yearOf(p)) === this.annee));
  }
  get orcidUrl(): string | null {
    const o = this.chercheur?.orcid;
    return o ? (o.startsWith('http') ? o : `https://orcid.org/${o}`) : null;
  }
}
