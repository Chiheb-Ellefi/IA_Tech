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
  }
}
