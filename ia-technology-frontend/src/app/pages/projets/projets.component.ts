import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ProjetMisEnAvantService } from '../../services/projet-mis-en-avant.service';
import { AuthService } from '../../services/auth.service';
import { ProjetMisEnAvant } from '../../models/projet-mis-en-avant.model';

/** Liste publique des projets saisis dans l'interface d'administration. */
@Component({
  selector: 'app-projets',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
<div class="container">
  <div class="page-header">
    <div><h1 class="page-title">Projets</h1><p class="page-subtitle">Les projets du laboratoire.</p></div>
    <a *ngIf="auth.isModerator()" routerLink="/moderateur/projets" class="btn-primary-modern">Gérer les projets</a>
  </div>
  <p *ngIf="erreur">Impossible de charger les projets.</p>
  <p *ngIf="charge && !erreur && !projets.length">Aucun projet publié pour le moment.</p>
  <div class="grid">
    <article *ngFor="let p of projets">
      <img *ngIf="p.imageUrl" [src]="p.imageUrl" [alt]="p.titre" loading="lazy">
      <div class="body">
        <h2>{{ p.titre }}</h2>
        <p>{{ p.description }}</p>
        <a *ngIf="p.lienPublication" [routerLink]="['/publications', p.lienPublication]">Publication liée →</a>
      </div>
    </article>
  </div>
</div>`,
  styles: [`
    .grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(290px, 1fr)); gap: 18px; }
    article { background: #fff; border: 1px solid var(--color-border); border-top: 4px solid var(--color-primary); border-radius: var(--radius-lg); overflow: hidden; box-shadow: var(--shadow-card); }
    img { width: 100%; height: 160px; object-fit: cover; display: block; }
    .body { padding: 18px 20px; } h2 { font-size: 18px; margin: 0 0 8px; }
  `]
})
export class ProjetsComponent implements OnInit {
  projets: ProjetMisEnAvant[] = [];
  charge = false;
  erreur = false;

  constructor(private service: ProjetMisEnAvantService, public auth: AuthService) {}

  ngOnInit(): void {
    this.service.getActifs().subscribe({
      next: p => { this.projets = p; this.charge = true; },
      error: () => { this.erreur = true; this.charge = true; }
    });
  }
}
