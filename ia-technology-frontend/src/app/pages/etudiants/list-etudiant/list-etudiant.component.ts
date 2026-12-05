import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { EtudiantService } from '../../../services/etudiant.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { Etudiant, KindEtudiant } from '../../../models/etudiant.model';
import { Chercheur } from '../../../models/chercheur.model';
import { LABEL_STATUT_ETUDIANT } from '../../../models/referentiels';
import { PublicationService } from '../../../services/publication.service';
import { Publication } from '../../../models/publication.model';
import { authorsOf, normalize, yearOf } from '../../../shared/public.util';

/** Liste publique des doctorants ou des mastériens (selon data.kind de la route), avec filtres. */
@Component({
  selector: 'app-list-etudiant',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './list-etudiant.component.html',
  styleUrls: ['./list-etudiant.component.scss']
})
export class ListEtudiantComponent implements OnInit {
  kind: KindEtudiant = 'doctorants';
  items: Etudiant[] = [];
  isLoading = true;
  private publications: Publication[] = [];
  readonly yearOf = yearOf;
  readonly statuts = LABEL_STATUT_ETUDIANT;

  recherche = '';
  filtreStatut = '';
  filtreEncadrant = '';
  filtreAnnee = '';
  filtreAxe = '';
  filtrePromotion = '';

  constructor(
    private route: ActivatedRoute,
    private service: EtudiantService,
    private auth: AuthService,
    private toast: ToastService,
    private publicationService: PublicationService
  ) {}

  get isAdmin(): boolean { return this.auth.isAdmin(); }
  get isDoctorant(): boolean { return this.kind === 'doctorants'; }
  get titre(): string { return this.isDoctorant ? 'Doctorants' : 'Étudiants en mastère de recherche'; }
  get nouveauLien(): string { return `/admin/${this.kind}/nouveau`; }
  get statutsDisponibles(): string[] { return this.isDoctorant ? ['EN_COURS', 'SOUTENU', 'ABANDON'] : ['EN_COURS', 'DIPLOME']; }

  ngOnInit(): void {
    this.kind = this.route.snapshot.data['kind'] as KindEtudiant;
    this.load();
    if (this.isDoctorant) {
      this.publicationService.getAll().subscribe({ next: p => this.publications = p, error: () => {} });
    }
  }

  load(): void {
    this.isLoading = true;
    this.service.list(this.kind).subscribe({
      next: l => { this.items = l; this.isLoading = false; },
      error: () => { this.isLoading = false; }
    });
  }

  /**
   * Publications d'un doctorant (§3.4) : les doctorants n'ont pas de fiche auteur,
   * on cherche donc « Prénom Nom » ou « Nom Prénom » dans la liste d'auteurs saisie.
   */
  publicationsDe(e: Etudiant): Publication[] {
    const names = [`${e.prenom} ${e.nom}`, `${e.nom} ${e.prenom}`].map(normalize);
    return this.publications.filter(p => {
      const authors = normalize(authorsOf(p));
      return names.some(n => authors.includes(n));
    });
  }

  sujet(e: Etudiant): string { return (this.isDoctorant ? e.sujetThese : e.sujetMemoire) || ''; }
  encadrants(e: Etudiant): Chercheur[] { return (this.isDoctorant ? e.directeurs : e.encadrants) || []; }

  get listeEncadrants(): Chercheur[] {
    const map = new Map<number, Chercheur>();
    this.items.forEach(i => this.encadrants(i).forEach(c => { if (c.id) map.set(c.id, c); }));
    return [...map.values()].sort((a, b) => a.nom.localeCompare(b.nom));
  }

  get axes(): { id: number; nom: string }[] {
    const map = new Map<number, string>();
    this.items.forEach(i => { if (i.axe?.id) map.set(i.axe.id, i.axe.nom); });
    return [...map].map(([id, nom]) => ({ id, nom }));
  }

  get promotions(): string[] {
    return [...new Set(this.items.map(i => i.promotion).filter((p): p is string => !!p))].sort().reverse();
  }

  get annees(): number[] {
    return [...new Set(this.items.map(i => i.anneePremiereInscription).filter((a): a is number => !!a))].sort((a, b) => b - a);
  }

  get filtres(): Etudiant[] {
    const q = this.recherche.trim().toLowerCase();
    return this.items.filter(e =>
      (!q || `${e.nom} ${e.prenom} ${this.sujet(e)}`.toLowerCase().includes(q)) &&
      (!this.filtreStatut || e.statut === this.filtreStatut) &&
      (!this.filtreEncadrant || this.encadrants(e).some(c => String(c.id) === this.filtreEncadrant)) &&
      (!this.filtreAnnee || String(e.anneePremiereInscription) === this.filtreAnnee) &&
      (!this.filtreAxe || String(e.axe?.id) === this.filtreAxe) &&
      (!this.filtrePromotion || e.promotion === this.filtrePromotion));
  }

  badge(e: Etudiant): string {
    return e.statut === 'EN_COURS' ? '' : e.statut === 'ABANDON' ? 'red' : 'green';
  }

  supprimer(e: Etudiant): void {
    if (!confirm(`Supprimer ${e.prenom} ${e.nom} ?`)) return;
    this.service.delete(this.kind, e.id!).subscribe(() => { this.toast.showSuccess('Supprimé'); this.load(); });
  }
}
