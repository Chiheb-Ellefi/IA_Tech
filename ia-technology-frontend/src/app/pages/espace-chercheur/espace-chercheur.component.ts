import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { environment } from '../../../environments/environment';
import { LABEL_TYPE_PUB } from '../../shared/public.util';
import { DocumentSearchService } from '../../services/document-search.service';
import { AdminDocument, STATUTS, TYPES_DOCUMENT, VISIBILITES } from '../../models/document.model';

const BASE = `${environment.apiUrl}/chercheur/moi`;
const VIDE = { titre: '', type: 'ARTICLE', annee: null as number | null, venue: '', doi: '', auteursTexte: '', classement: '', citations: null as number | null, resume: '', motsCles: '' };
const VIDE_ETUDIANT = { kind: 'doctorants' as 'doctorants' | 'masteriens', nom: '', prenom: '', sujet: '', anneePremiereInscription: new Date().getFullYear(), statut: 'EN_COURS', dateSoutenance: '', mention: '', promotion: '' };

/** Espace chercheur (§4.2, §7.3, §23.1) : modifier sa fiche, proposer ses publications, gérer ses encadrements et déposer ses documents. */
@Component({
  selector: 'app-espace-chercheur',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
  <div class="container">
    <div class="page-header"><div>
      <h1 class="page-title">Mon espace chercheur</h1>
      <p class="page-subtitle">Votre fiche publique, vos publications, vos encadrements et vos dépôts documentaires.</p>
    </div>
    <div style="display:flex;gap:8px;flex-wrap:wrap;align-items:center" *ngIf="fiche">
      <input type="number" class="form-control" style="width:92px" aria-label="Année fiche d'activité" [(ngModel)]="activityYear">
      <button type="button" class="btn-secondary-modern" (click)="downloadActivity('pdf')">Fiche PDF</button>
      <button type="button" class="btn-secondary-modern" (click)="downloadActivity('docx')">Fiche Word</button>
      <a class="btn-secondary-modern" [routerLink]="['/chercheurs', fiche.id]">Voir ma page publique</a>
    </div></div>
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

    <section class="form-card" style="max-width:none; margin-top:20px" *ngIf="fiche">
      <div class="form-section-label" style="margin-top:0">Mes encadrements ({{ doctorants.length + masteriens.length }})</div>
      <table class="table-modern w-100" *ngIf="doctorants.length || masteriens.length">
        <thead><tr><th>Type</th><th>Nom et prénom</th><th>Sujet</th><th>Statut</th><th></th></tr></thead>
        <tbody>
          <tr *ngFor="let d of doctorants">
            <td>Doctorant</td><td>{{ d.prenom }} {{ d.nom }}</td><td>{{ d.sujetThese || '—' }}</td><td>{{ d.statut }}</td>
            <td><button type="button" class="link" (click)="editEtudiant('doctorants', d)">Modifier</button></td>
          </tr>
          <tr *ngFor="let m of masteriens">
            <td>Mastère</td><td>{{ m.prenom }} {{ m.nom }}</td><td>{{ m.sujetMemoire || '—' }}</td><td>{{ m.statut }}</td>
            <td><button type="button" class="link" (click)="editEtudiant('masteriens', m)">Modifier</button></td>
          </tr>
        </tbody>
      </table>

      <form (ngSubmit)="saveEtudiant()" #ef="ngForm">
        <div class="form-section-label">{{ editStudentId ? 'Modifier un encadrement' : 'Ajouter un encadrement' }}</div>
        <div class="form-row-3">
          <div class="form-group-field"><label class="form-label" for="ee-kind">Catégorie</label>
            <select id="ee-kind" name="kind" class="form-select" [(ngModel)]="etu.kind" [disabled]="!!editStudentId" (ngModelChange)="onKindChange()">
              <option value="doctorants">Doctorant</option>
              <option value="masteriens">Étudiant en mastère</option>
            </select></div>
          <div class="form-group-field"><label class="form-label" for="ee-nom">Nom *</label><input id="ee-nom" name="nom" class="form-control" required [(ngModel)]="etu.nom"></div>
          <div class="form-group-field"><label class="form-label" for="ee-prenom">Prénom *</label><input id="ee-prenom" name="prenom" class="form-control" required [(ngModel)]="etu.prenom"></div>
        </div>
        <div class="form-group-field"><label class="form-label" for="ee-sujet">Sujet *</label><input id="ee-sujet" name="sujet" class="form-control" required [(ngModel)]="etu.sujet"></div>
        <div class="form-row-3">
          <div class="form-group-field"><label class="form-label" for="ee-annee">1re inscription</label><input id="ee-annee" name="annee" type="number" class="form-control" [(ngModel)]="etu.anneePremiereInscription"></div>
          <div class="form-group-field"><label class="form-label" for="ee-statut">Statut</label>
            <select id="ee-statut" name="statut" class="form-select" [(ngModel)]="etu.statut">
              <option value="EN_COURS">En cours</option>
              <option *ngIf="etu.kind === 'doctorants'" value="SOUTENU">Soutenu</option>
              <option *ngIf="etu.kind === 'masteriens'" value="DIPLOME">Diplômé</option>
              <option value="ABANDON">Abandon</option>
            </select></div>
          <div class="form-group-field" *ngIf="etu.kind === 'masteriens'"><label class="form-label" for="ee-promo">Promotion</label><input id="ee-promo" name="promo" class="form-control" placeholder="2025-2026" [(ngModel)]="etu.promotion"></div>
          <div class="form-group-field" *ngIf="etu.statut === 'SOUTENU' || etu.statut === 'DIPLOME'"><label class="form-label" for="ee-sout">Date de soutenance *</label><input id="ee-sout" name="dateSoutenance" type="date" class="form-control" required [(ngModel)]="etu.dateSoutenance"></div>
        </div>
        <div class="form-actions">
          <button type="button" class="btn-secondary-modern" *ngIf="editStudentId" (click)="cancelEtudiant()">Annuler</button>
          <button type="submit" class="btn-primary-modern" [disabled]="ef.invalid || busy">{{ editStudentId ? 'Mettre à jour' : 'Ajouter l’encadrement' }}</button>
        </div>
      </form>
    </section>

    <section class="form-card" style="max-width:none; margin-top:20px" *ngIf="fiche">
      <div class="form-section-label" style="margin-top:0">Mes documents (Moteur de recherche)</div>
      <p class="form-hint">Déposez vos PDF ou DOCX (statut « À vérifier »). Un administrateur validera et publiera le document.</p>
      <div class="form-row-3">
        <div class="form-group-field"><label class="form-label" for="ed-type">Type</label>
          <select id="ed-type" class="form-select" [(ngModel)]="docType">
            <option *ngFor="let t of docTypes | keyvalue" [value]="t.key">{{ t.value }}</option>
          </select></div>
        <div class="form-group-field"><label class="form-label" for="ed-pub">Rattacher à une publication</label>
          <select id="ed-pub" class="form-select" [(ngModel)]="docFicheId">
            <option [ngValue]="undefined">— Aucune —</option>
            <option *ngFor="let p of publications" [ngValue]="p.id">{{ p.titre }}</option>
          </select></div>
        <div class="form-group-field"><label class="form-label" for="ed-file">Fichier PDF / DOCX</label>
          <input id="ed-file" type="file" accept=".pdf,.docx" class="form-control" (change)="uploadDocument($any($event.target).files)"></div>
      </div>
      <div class="form-actions" style="margin-bottom:12px">
        <button type="button" class="btn-secondary-modern" (click)="loadDocuments()">Actualiser le suivi</button>
      </div>
      <p role="status" *ngIf="docMessage">{{ docMessage }}</p>

      <table class="table-modern w-100" *ngIf="myDocs.length">
        <thead><tr><th>Titre</th><th>Type</th><th>Statut</th><th>Visibilité</th><th></th></tr></thead>
        <tbody><tr *ngFor="let d of myDocs">
          <td>{{ d.titre }}</td>
          <td>{{ docTypes[d.type] || d.type }}</td>
          <td>{{ docStatuts[d.statut] || d.statut }}<span *ngIf="d.message"> — {{ d.message }}</span></td>
          <td>{{ visibilites[d.visibilite] || d.visibilite }}</td>
          <td>
            <button type="button" class="link" *ngIf="d.statut !== 'PUBLIE' && d.statut !== 'EN_TRAITEMENT'" (click)="openDocEdit(d.id)">Vérifier / modifier</button>
            <a *ngIf="d.statut === 'PUBLIE'" [routerLink]="['/documents', d.id]">Voir</a>
          </td>
        </tr></tbody>
      </table>

      <form *ngIf="editingDoc" (ngSubmit)="saveDocEdit()" style="margin-top:14px">
        <div class="form-section-label">Corriger les métadonnées — {{ editingDoc.titre }}</div>
        <div class="form-row-2">
          <div class="form-group-field"><label class="form-label" for="edm-titre">Titre</label><input id="edm-titre" name="dtitre" class="form-control" required [(ngModel)]="editingDoc.titre"></div>
          <div class="form-group-field"><label class="form-label" for="edm-vis">Visibilité demandée</label>
            <select id="edm-vis" name="dvis" class="form-select" [(ngModel)]="editingDoc.visibilite">
              <option *ngFor="let v of visibilites | keyvalue" [value]="v.key">{{ v.value }}</option>
            </select></div>
        </div>
        <label class="form-check-line" style="display:flex;gap:8px;align-items:center;margin:8px 0">
          <input type="checkbox" name="dattest" [(ngModel)]="editingDoc.attestation">
          J'ai le droit de diffuser ce fichier (requis pour « Public »)
        </label>
        <div class="form-actions">
          <button type="button" class="btn-secondary-modern" (click)="editingDoc = null">Fermer</button>
          <button type="submit" class="btn-primary-modern" [disabled]="busy">Enregistrer les métadonnées</button>
        </div>
      </form>
    </section>
  </div>`
})
export class EspaceChercheurComponent implements OnInit {
  readonly types = LABEL_TYPE_PUB;
  readonly classements = ['Q1', 'Q2', 'Q3', 'Q4', 'A*', 'A', 'B', 'C'];
  readonly docTypes = TYPES_DOCUMENT;
  readonly docStatuts = STATUTS;
  readonly visibilites = VISIBILITES;
  fiche: any = null;
  publications: any[] = [];
  pub: any = { ...VIDE };
  editId: number | null = null;

  doctorants: any[] = [];
  masteriens: any[] = [];
  etu: any = { ...VIDE_ETUDIANT };
  editStudentId: number | null = null;

  myDocs: AdminDocument[] = [];
  docType = 'ARTICLE';
  docFicheId: number | undefined;
  docMessage = '';
  editingDoc: AdminDocument | null = null;
  activityYear = new Date().getFullYear() - 1;

  busy = false;
  error = '';

  constructor(private http: HttpClient, private docSearch: DocumentSearchService) {}

  ngOnInit(): void {
    this.http.get<any>(BASE).subscribe({
      next: f => { this.fiche = f; this.loadPublications(); this.loadEncadrements(); this.loadDocuments(); },
      error: err => this.error = err.error?.message || 'Fiche chercheur introuvable.'
    });
  }

  loadPublications(): void {
    this.http.get<any[]>(`${BASE}/publications`).subscribe(p => this.publications = p);
  }

  loadEncadrements(): void {
    this.http.get<{ doctorants: any[]; masteriens: any[] }>(`${BASE}/encadrements`).subscribe({
      next: r => { this.doctorants = r.doctorants || []; this.masteriens = r.masteriens || []; },
      error: () => {}
    });
  }

  loadDocuments(): void {
    this.docSearch.myDocuments().subscribe({
      next: d => this.myDocs = d,
      error: () => {}
    });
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

  onKindChange(): void {
    if (this.etu.kind === 'doctorants' && this.etu.statut === 'DIPLOME') this.etu.statut = 'SOUTENU';
    if (this.etu.kind === 'masteriens' && this.etu.statut === 'SOUTENU') this.etu.statut = 'DIPLOME';
  }

  editEtudiant(kind: 'doctorants' | 'masteriens', e: any): void {
    this.editStudentId = e.id;
    this.etu = {
      kind,
      nom: e.nom || '',
      prenom: e.prenom || '',
      sujet: kind === 'doctorants' ? (e.sujetThese || '') : (e.sujetMemoire || ''),
      anneePremiereInscription: e.anneePremiereInscription || null,
      statut: e.statut || 'EN_COURS',
      dateSoutenance: e.dateSoutenance || '',
      mention: e.mention || '',
      promotion: e.promotion || '',
      encadrantIds: (kind === 'doctorants' ? e.directeurs : e.encadrants || []).map((c: any) => c.id)
    };
  }

  cancelEtudiant(): void { this.editStudentId = null; this.etu = { ...VIDE_ETUDIANT }; }

  saveEtudiant(): void {
    this.busy = true;
    const kind = this.etu.kind;
    const body = {
      nom: this.etu.nom,
      prenom: this.etu.prenom,
      sujet: this.etu.sujet,
      anneePremiereInscription: this.etu.anneePremiereInscription || null,
      statut: this.etu.statut,
      dateSoutenance: this.etu.dateSoutenance || null,
      mention: this.etu.mention || null,
      promotion: kind === 'masteriens' ? (this.etu.promotion || null) : null,
      encadrantIds: this.etu.encadrantIds || []
    };
    const req$ = this.editStudentId
      ? this.http.put(`${BASE}/${kind}/${this.editStudentId}`, body)
      : this.http.post(`${BASE}/${kind}`, body);
    req$.subscribe({
      next: () => { this.busy = false; this.cancelEtudiant(); this.loadEncadrements(); this.error = ''; },
      error: err => { this.busy = false; this.error = err.error?.message || 'Enregistrement impossible.'; }
    });
  }

  uploadDocument(files: FileList | null): void {
    if (!files?.length) return;
    this.docMessage = 'Téléversement en cours…';
    this.docSearch.upload(Array.from(files), this.docType, this.docFicheId ? 'publication' : '', this.docFicheId).subscribe({
      next: r => {
        const first = r.resultats?.[0];
        this.docMessage = first?.erreur ? first.erreur : `Document n° ${first?.id} déposé (traitement lancé).`;
        this.loadDocuments();
      },
      error: err => { this.docMessage = err.error?.detail || 'Dépôt impossible.'; }
    });
  }

  openDocEdit(id: number): void {
    this.docSearch.myDocumentGet(id).subscribe({
      next: d => this.editingDoc = { ...d, attestation: !!d.attestation },
      error: err => this.docMessage = err.error?.detail || 'Chargement impossible.'
    });
  }

  saveDocEdit(): void {
    if (!this.editingDoc) return;
    this.busy = true;
    this.docSearch.patch(this.editingDoc.id, {
      titre: this.editingDoc.titre,
      visibilite: this.editingDoc.visibilite,
      attestation: !!this.editingDoc.attestation
    }).subscribe({
      next: () => { this.busy = false; this.editingDoc = null; this.docMessage = 'Métadonnées enregistrées.'; this.loadDocuments(); },
      error: err => { this.busy = false; this.docMessage = err.error?.detail || 'Modification impossible.'; }
    });
  }

  downloadActivity(format: 'pdf' | 'docx'): void {
    this.http.get(`${BASE}/activity`, {
      params: { year: String(this.activityYear), format },
      responseType: 'blob'
    }).subscribe({
      next: blob => {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `LIMTIC_Activite_${this.activityYear}.${format}`;
        a.click();
        URL.revokeObjectURL(url);
      },
      error: () => this.error = 'Téléchargement de la fiche d’activité impossible.'
    });
  }
}
