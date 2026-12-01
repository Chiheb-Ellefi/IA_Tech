import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AsyncPipe, NgFor, NgIf } from '@angular/common';
import { SiteSettingsService } from '../../services/site-settings.service';

@Component({
  selector: 'app-footer',
  standalone: true,
  imports: [RouterLink, AsyncPipe, NgIf, NgFor],
  template: `
    <footer>
      <div class="inner">
        <div>
          <strong>{{ settings.name }}</strong>
          <p>{{ (settings.settings$ | async)?.description || "Laboratoire de recherche en Informatique, Modélisation et Traitement de l'Information et de la Connaissance." }}</p>
          <p *ngIf="settings.reseaux.length"><a *ngFor="let r of settings.reseaux" [href]="r.url" target="_blank" rel="noopener" style="margin-right:12px">{{ r.nom }}</a></p>
        </div>
        <nav aria-label="Pied de page">
          <a routerLink="/chercheurs">Chercheurs</a>
          <a routerLink="/publications">Publications</a>
          <a routerLink="/projets">Projets</a>
          <a routerLink="/recherche">Recherche</a>
          <a routerLink="/contact">Contact</a>
        </nav>
        <div class="logos">
          <img src="assets/logos/isi.png" alt="Institut Supérieur d'Informatique">
          <img src="assets/logos/utm.png" alt="Université de Tunis El Manar">
        </div>
      </div>
      <p class="copy">© {{ year }} {{ settings.name }} — ISI, Université de Tunis El Manar</p>
    </footer>`,
  styles: [`
    footer { background: #fff; border-top: 4px solid var(--limtic-lime); padding: 28px 24px 12px; }
    .inner { max-width: 1200px; margin: 0 auto; display: flex; flex-wrap: wrap; gap: 28px; justify-content: space-between; align-items: center; }
    .inner > div:first-child { max-width: 360px; font-size: 14px; color: var(--color-text-secondary); }
    strong { color: var(--limtic-navy); font-size: 18px; }
    p { margin: 6px 0 0; }
    nav { display: flex; flex-wrap: wrap; gap: 18px; font-size: 14px; }
    .logos { display: flex; gap: 16px; align-items: center; }
    .logos img { height: 56px; width: auto; }
    .copy { text-align: center; font-size: 12px; color: var(--color-text-secondary); margin-top: 20px; }
  `]
})
export class FooterComponent {
  constructor(public settings: SiteSettingsService) {}
  year = new Date().getFullYear();
}
