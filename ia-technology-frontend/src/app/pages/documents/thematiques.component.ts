import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { DocumentSearchService } from '../../services/document-search.service';

@Component({
  selector: 'app-thematiques',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
<div class="container">
  <div class="page-header">
    <div class="page-header-content">
      <div class="page-header-icon"><i class="fas fa-shapes"></i></div>
      <div><h1 class="page-title">Thématiques</h1><p class="page-subtitle">Axes de recherche et thèmes du laboratoire.</p></div>
    </div>
    <a routerLink="/recherche" class="btn-secondary-modern"><i class="fas fa-search"></i> Recherche</a>
  </div>
  <div class="alert-form error" *ngIf="erreur">Le moteur de recherche est indisponible.</div>

  <section *ngIf="clusters.length" style="margin-bottom:24px">
    <h2>Carte thématique interactive ({{ totalDocs }} document(s))</h2>
    <div style="display:flex;flex-wrap:wrap;gap:14px;align-items:stretch">
      <article class="card" *ngFor="let c of clusters"
               [style.flex]="'1 1 ' + (220 + c.poids * 140) + 'px'"
               style="border-top:4px solid var(--color-primary)">
        <h3 style="margin-top:0">
          <a routerLink="/recherche" [queryParams]="c.nom === 'Non classé' ? {} : { axe: c.nom }">{{ c.nom }}</a>
        </h3>
        <div class="meta"><strong>{{ c.nombre }}</strong> document(s) · poids {{ c.poids }}</div>
        <div class="tags" style="margin:8px 0">
          <a class="chip" *ngFor="let k of c.mots_cles" routerLink="/recherche" [queryParams]="{ q: '&quot;' + k + '&quot;' }">{{ k }}</a>
        </div>
        <div class="meta" *ngIf="c.evolution.length">
          Évolution :
          <span *ngFor="let e of c.evolution; let last = last">{{ e.annee }} ({{ e.nombre }})<span *ngIf="!last"> · </span></span>
        </div>
        <div *ngFor="let ex of c.exemples" class="meta" style="margin-top:4px">
          • <a [routerLink]="['/documents', ex.id]">{{ ex.titre }}</a>
        </div>
      </article>
    </div>
  </section>

  <ng-container *ngFor="let section of sections">
    <h2 *ngIf="section.items.length">{{ section.titre }}</h2>
    <div class="grid-cards">
      <article class="card" *ngFor="let t of section.items">
        <h3><a routerLink="/recherche" [queryParams]="section.params(t)">{{ t.nom }}</a></h3>
        <div class="meta">{{ t.nombre }} document(s)</div>
        <div class="tags"><span class="pill gray" *ngFor="let k of t.mots_cles || t.variantes">{{ k }}</span></div>
        <div *ngFor="let d of t.recents" class="meta"><a [routerLink]="['/documents', d.id]">{{ d.titre }}</a></div>
      </article>
    </div>
  </ng-container>
</div>`,
  styleUrls: ['./documents.scss']
})
export class ThematiquesComponent implements OnInit {
  erreur = false;
  totalDocs = 0;
  clusters: any[] = [];
  sections: { titre: string; items: any[]; params: (t: any) => Record<string, string> }[] = [];

  constructor(private service: DocumentSearchService) {}

  ngOnInit(): void {
    this.service.themes().subscribe({
      next: r => this.sections = [
        { titre: 'Axes de recherche', items: r.axes, params: t => ({ axe: t.nom }) },
        { titre: 'Thèmes du lexique', items: r.themes, params: t => ({ q: `"${t.nom}"` }) }
      ],
      error: () => this.erreur = true
    });
    this.service.themeMap().subscribe({
      next: m => { this.totalDocs = m.total_documents; this.clusters = m.clusters; },
      error: () => {}
    });
  }
}
