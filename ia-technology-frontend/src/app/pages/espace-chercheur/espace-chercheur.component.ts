import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { environment } from '../../../environments/environment';
import { LABEL_TYPE_PUB } from '../../shared/public.util';

const BASE = `${environment.apiUrl}/chercheur/moi`;
const VIDE = { titre: '', type: 'ARTICLE', annee: null as number | null, venue: '', doi: '', auteursTexte: '', classement: '', citations: null as number | null, resume: '', motsCles: '' };

/** Espace chercheur (§4.2) : modifier sa fiche, proposer ses publications (validées par l'administration). */
@Component({
  selector: 'app-espace-chercheur',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
  <div class="container">
    <div class="page-header"><div>
      <h1 class="page-title">Mon espace chercheur</h1>
      <p class="page-subtitle">Votre fiche publique et vos publications. Les publications proposées sont publiées après validation.</p>
    </div><a *ngIf="fiche" class="btn-secondary-modern" [routerLink]="['/chercheurs', fiche.id]">Voir ma page publique</a></div>
    <p role="alert" *ngIf="error">{{ error }}</p>

    <form class="form-card" style="max-width:none" *ngIf="fiche" (ngSubmit)="saveFiche()">
      <div class="form-section-label" style="margin-top:0">Ma fiche — {{ fiche.prenom }} {{ fiche.nom }}</div>
      <div class="form-row-3">
        <div class="form-group-field"><label class="form-label" for="ec-tel">Téléphone</label><input id="ec-tel" name="telephone" class="form-control" [(ngModel)]="fiche.telephone"></div>
        <div class="form-group-field"><label class="form-label" for="ec-bur">Bureau</label><input id="ec-bur" name="bureau" class="form-control" [(ngModel)]="fiche.bureau"></div>
        <div class="form-group-field"><label class="form-label" for="ec-spe">Spécialité</label><input id="ec-spe" name="specialite" class="form-control" [(ngModel)]="fiche.specialite"></div>
      </div>
      <div class="form-group-field"><label class="form-label" for="ec-bio">Biographie</label><textarea id="ec-bio" name="biographie" rows="4" class="form-control" [(ngModel)]="fiche.biographie"></textarea></div>
      <div class="form-row-2">
        <div class="form-group-field"><label class="form-label" for="ec-orcid">ORCID</label><input id="ec-orcid" name="orcid" class="form-control" [(ngModel)]="fiche.orcid"></div>
        <div class="form-group-field"><label class="form-label" for="ec-gs">Google Scholar</label><input id="ec-gs" name="gs" class="form-control" [(ngModel)]="fiche.googleScholarUrl"></div>
        <div class="form-group-field"><label class="form-label" for="ec-rg">ResearchGate</label><input id="ec-rg" name="rg" class="form-control" [(ngModel)]="fiche.researchGateUrl"></div>
        <div class="form-group-field"><label class="form-label" for="ec-li">LinkedIn</label><input id="ec-li" name="li" class="form-control" [(ngModel)]="fiche.linkedinUrl"></div>
      </div>
      <div class="form-actions"><button type="submit" class="btn-primary-modern" [disabled]="busy">Enregistrer ma fiche</button></div>
    </form>

    <section class="form-card" style="max-width:none; margin-top:20px" *ngIf="fiche">
      <div class="form-section-label" style="margin-top:0">Mes publications ({{ publications.length }})</div>
      <table class="table-modern w-100" *ngIf="publications.length">
        <thead><tr><th>Titre</th><th>Année</th><th>Statut</th><th></th></tr></thead>
        <tbody><tr *ngFor="let p of publications">
          <td>{{ p.titre }}</td><td>{{ p.annee || '—' }}</td>
          <td>{{ p.statut === 'BROUILLON' ? 'Brouillon' : p.statut === 'SOUMIS' ? 'En attente de validation' : 'Publiée' }}</td>
          <td><button type="button" class="link" *ngIf="p.statut === 'BROUILLON' || p.statut === 'SOUMIS'" (click)="edit(p)">Modifier</button></td>
        </tr></tbody>
      </table>

      <form (ngSubmit)="savePublication()" #pf="ngForm">
        <div class="form-section-label">{{ editId ? 'Modifier la publication' : 'Proposer une publication' }}</div>
        <div class="form-group-field"><label class="form-label" for="ep-titre">Titre *</label><input id="ep-titre" name="titre" class="form-control" required [(ngModel)]="pub.titre"></div>
        <div class="form-row-3">
          <div class="form-group-field"><label class="form-label" for="ep-type">Type</label>
            <select id="ep-type" name="type" class="form-select" [(ngModel)]="pub.type"><option *ngFor="let t of types | keyvalue" [value]="t.key">{{ t.value }}</option></select></div>
          <div class="form-group-field"><label class="form-label" for="ep-annee">Année *</label><input id="ep-annee" name="annee" type="number" class="form-control" required [(ngModel)]="pub.annee"></div>
          <div class="form-group-field"><label class="form-label" for="ep-cit">Citations</label><input id="ep-cit" name="citations" type="number" min="0" class="form-control" [(ngModel)]="pub.citations"></div>
        </div>
        <div class="form-row-2">
          <div class="form-group-field"><label class="form-label" for="ep-venue">Journal ou conférence</label><input id="ep-venue" name="venue" class="form-control" [(ngModel)]="pub.venue"></div>
          <div class="form-group-field"><label class="form-label" for="ep-class">Classement</label><input id="ep-class" name="classement" class="form-control" list="ep-classements" [(ngModel)]="pub.classement">
            <datalist id="ep-classements"><option *ngFor="let c of classements" [value]="c"></option></datalist></div>
          <div class="form-group-field"><label class="form-label" for="ep-doi">DOI</label><input id="ep-doi" name="doi" class="form-control" [(ngModel)]="pub.doi"></div>
          <div class="form-group-field"><label class="form-label" for="ep-aut">Tous les auteurs, dans l'ordre</label><input id="ep-aut" name="auteurs" class="form-control" [(ngModel)]="pub.auteursTexte"></div>
        </div>
        <div class="form-group-field"><label class="form-label" for="ep-res">Résumé</label><textarea id="ep-res" name="resume" rows="3" class="form-control" [(ngModel)]="pub.resume"></textarea></div>
        <div class="form-actions">
          <button type="button" class="btn-secondary-modern" *ngIf="editId" (click)="cancel()">Annuler</button>
          <button type="button" class="btn-secondary-modern" [disabled]="pf.invalid || busy" (click)="savePublication('BROUILLON')">Garder en brouillon</button>
          <button type="submit" class="btn-primary-modern" [disabled]="pf.invalid || busy">Soumettre à validation</button>
        </div>
      </form>
    </section>
  </div>`
})
export class EspaceChercheurComponent implements OnInit {
  readonly types = LABEL_TYPE_PUB;
  readonly classements = ['Q1', 'Q2', 'Q3', 'Q4', 'A*', 'A', 'B', 'C'];
  fiche: any = null;
  publications: any[] = [];
  pub: any = { ...VIDE };
  editId: number | null = null;
  busy = false;
  error = '';

  constructor(private http: HttpClient) {}

  ngOnInit(): void {
    this.http.get<any>(BASE).subscribe({
      next: f => { this.fiche = f; this.loadPublications(); },
      error: err => this.error = err.error?.message || 'Fiche chercheur introuvable.'
    });
  }

  loadPublications(): void {
    this.http.get<any[]>(`${BASE}/publications`).subscribe(p => this.publications = p);
  }

  saveFiche(): void {
    this.busy = true;
    this.http.put<any>(BASE, this.fiche).subscribe({
      next: f => { this.fiche = f; this.busy = false; this.error = ''; },
      error: err => { this.busy = false; this.error = err.error?.message || 'Enregistrement impossible.'; }
    });
  }

  edit(p: any): void {
    this.editId = p.id;
    this.pub = { ...VIDE, ...p, chercheurIds: (p.chercheurs || []).map((c: any) => c.id), domaineId: p.domaine?.id };
    delete this.pub.chercheurs;
    delete this.pub.domaine;
  }

  cancel(): void { this.editId = null; this.pub = { ...VIDE }; }

  savePublication(statut = 'SOUMIS'): void {
    this.busy = true;
    const body = { ...this.pub, statut };
    const request$ = this.editId ? this.http.put(`${BASE}/publications/${this.editId}`, body) : this.http.post(`${BASE}/publications`, body);
    request$.subscribe({
      next: () => { this.busy = false; this.cancel(); this.loadPublications(); this.error = ''; },
      error: err => { this.busy = false; this.error = err.error?.message || 'Enregistrement impossible.'; }
    });
  }
}
