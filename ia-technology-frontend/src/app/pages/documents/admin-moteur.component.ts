import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { DocumentSearchService } from '../../services/document-search.service';
import { ToastService } from '../../services/toast.service';
import { LexiqueTerme } from '../../models/document.model';

@Component({
  selector: 'app-admin-moteur',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
<div class="container">
  <div class="page-header">
    <div class="page-header-content">
      <div class="page-header-icon"><i class="fas fa-gear"></i></div>
      <div><h1 class="page-title">Moteur de recherche</h1><p class="page-subtitle">Index, statistiques et lexique thématique.</p></div>
    </div>
    <a routerLink="/admin/documents" class="btn-secondary-modern">Documents</a>
  </div>

  <div class="grid-cards">
    <div class="card" *ngIf="index"><h3>Index</h3>
      <div>{{ index.documents_indexes }} document(s) indexé(s), {{ index.passages }} passage(s)</div>
      <div class="actions"><button type="button" class="btn-secondary-modern" (click)="rebuild()">Réindexer tout</button></div></div>
    <div class="card" *ngIf="stats"><h3>Recherches (12 mois)</h3>
      <div>{{ stats.requetes }} requête(s), {{ stats.temps_moyen_ms }} ms en moyenne, taux de clic {{ stats.taux_clic | percent }}</div></div>
    <div class="card" *ngIf="stats"><h3>Couverture</h3>
      <div>Publiés : {{ stats.couverture.publies }} · résumé : {{ stats.couverture.avec_resume }} · mots-clés : {{ stats.couverture.avec_mots_cles }} · axes : {{ stats.couverture.avec_axes }} · échecs : {{ stats.couverture.echecs }}</div></div>
    <div class="card" *ngIf="stats"><h3>Requêtes fréquentes</h3><div *ngFor="let q of stats.frequentes">{{ q.texte }} ({{ q.nombre }})</div></div>
    <div class="card" *ngIf="stats"><h3>Sans résultat</h3><div *ngFor="let q of stats.sans_resultat">{{ q.texte }} ({{ q.nombre }})</div></div>
    <div class="card" *ngIf="stats"><h3>Documents consultés</h3><div *ngFor="let d of stats.plus_consultes">{{ d.titre }} ({{ d.consultations }})</div></div>
  </div>

  <h2>Lexique thématique</h2>
  <form class="card" (ngSubmit)="add()">
    <div class="form-row-3">
      <input name="terme" class="input-modern" placeholder="Terme canonique" [(ngModel)]="terme" aria-label="Terme">
      <input name="variantes" class="input-modern" placeholder="Variantes séparées par des virgules" [(ngModel)]="variantes" aria-label="Variantes">
      <input name="axe" class="input-modern" placeholder="Axe (facultatif)" [(ngModel)]="axe" aria-label="Axe">
    </div>
    <div class="actions">
      <button type="submit" class="btn-primary-modern" [disabled]="terme.trim().length < 2">Enregistrer</button>
      <button type="button" class="btn-secondary-modern" (click)="fromPublications()">Importer les mots-clés des publications</button>
      <label class="meta">CSV (terme;var1|var2;axe) <input type="file" accept=".csv" (change)="importCsv($any($event.target).files)"></label>
    </div>
  </form>
  <div class="table-wrap">
    <table>
      <thead><tr><th>Terme</th><th>Variantes</th><th>Axe</th><th></th></tr></thead>
      <tbody>
        <tr *ngFor="let t of lexique">
          <td>{{ t.terme }}</td><td>{{ t.variantes.join(', ') }}</td><td>{{ t.axe }}</td>
          <td><button type="button" class="linklike" (click)="edit(t)">Modifier</button>
              <button type="button" class="linklike" (click)="remove(t)">Supprimer</button></td>
        </tr>
      </tbody>
    </table>
  </div>

  <ng-container *ngIf="auth.isSuperAdmin() && engine">
    <h2 style="margin-top:24px">Paramètres du moteur (super-administrateur)</h2>
    <form class="card" (ngSubmit)="saveEngine()">
      <div class="form-row-3">
        <label class="meta">Poids Titre <input name="w0" type="number" step="0.1" min="0" class="input-modern" [(ngModel)]="engine.weights[0]"></label>
        <label class="meta">Poids Mots-clés <input name="w1" type="number" step="0.1" min="0" class="input-modern" [(ngModel)]="engine.weights[1]"></label>
        <label class="meta">Poids Résumé <input name="w2" type="number" step="0.1" min="0" class="input-modern" [(ngModel)]="engine.weights[2]"></label>
        <label class="meta">Poids Auteurs <input name="w3" type="number" step="0.1" min="0" class="input-modern" [(ngModel)]="engine.weights[3]"></label>
        <label class="meta">Poids Texte <input name="w4" type="number" step="0.1" min="0" class="input-modern" [(ngModel)]="engine.weights[4]"></label>
        <label class="meta">Poids Bibliographie <input name="w5" type="number" step="0.1" min="0" class="input-modern" [(ngModel)]="engine.weights[5]"></label>
      </div>
      <div class="form-row-3" style="margin-top:10px">
        <label class="meta">Seuil sémantique (0–1) <input name="st" type="number" step="0.01" min="0" max="1" class="input-modern" [(ngModel)]="engine.semantic_threshold"></label>
        <label class="meta">Fusion RRF (k) <input name="rk" type="number" min="1" max="500" class="input-modern" [(ngModel)]="engine.rrf_k"></label>
        <label class="meta">Modèle sémantique <input name="sm" class="input-modern" [(ngModel)]="engine.semantic_model" placeholder="intfloat/multilingual-e5-small"></label>
        <label class="meta">Bonus récence <input name="rb" type="number" step="0.1" min="0" max="10" class="input-modern" [(ngModel)]="engine.recency_bonus"></label>
        <label class="meta">Cross-encoder (RS-30) <input name="ce" class="input-modern" [(ngModel)]="engine.cross_encoder_model" placeholder="cross-encoder/ms-marco-MiniLM-L-6-v2"></label>
      </div>
      <div class="actions"><button type="submit" class="btn-primary-modern">Enregistrer les paramètres</button></div>
    </form>
  </ng-container>
</div>`,
  styleUrls: ['./documents.scss']
})
export class AdminMoteurComponent implements OnInit {
  index: any;
  stats: any;
  lexique: LexiqueTerme[] = [];
  terme = '';
  variantes = '';
  axe = '';
  engine: { weights: number[]; semantic_threshold: number; rrf_k: number; semantic_model: string; recency_bonus: number; cross_encoder_model: string } | null = null;

  constructor(private service: DocumentSearchService, private toast: ToastService, public auth: AuthService) {}

  ngOnInit(): void { this.load(); }

  load(): void {
    this.service.indexStatus().subscribe(r => this.index = r);
    this.service.stats().subscribe(r => this.stats = r);
    this.service.lexique().subscribe(r => this.lexique = r);
    if (this.auth.isSuperAdmin()) {
      this.service.engineSettings().subscribe(r => this.engine = r);
    }
  }

  saveEngine(): void {
    if (!this.engine) return;
    this.service.saveEngineSettings(this.engine).subscribe({
      next: r => { this.engine = r; this.toast.showSuccess('Paramètres du moteur enregistrés'); },
      error: err => this.toast.showError(err?.error?.detail || 'Enregistrement impossible')
    });
  }

  rebuild(): void {
    this.service.rebuild().subscribe(r => { this.toast.showSuccess(`${r.documents_indexes} document(s) réindexé(s)`); this.load(); });
  }

  add(): void {
    this.service.saveTerm({ terme: this.terme, variantes: this.variantes.split(','), axe: this.axe || null }).subscribe(() => {
      this.terme = this.variantes = this.axe = '';
      this.load();
    });
  }

  edit(t: LexiqueTerme): void {
    this.terme = t.terme;
    this.variantes = t.variantes.join(', ');
    this.axe = t.axe ?? '';
  }

  remove(t: LexiqueTerme): void { this.service.deleteTerm(t.id!).subscribe(() => this.load()); }

  fromPublications(): void {
    this.service.lexiqueFromPublications().subscribe(r => { this.toast.showSuccess(`${r.crees} terme(s) ajouté(s)`); this.load(); });
  }

  importCsv(files: FileList | null): void {
    if (files?.length) this.service.importLexique(files[0]).subscribe(r => { this.toast.showSuccess(`${r.importes} terme(s) importé(s)`); this.load(); });
  }
}
