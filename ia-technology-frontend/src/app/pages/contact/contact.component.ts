import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';

/** Coordonnées à confirmer avec le laboratoire ; tant que l'e-mail est vide, le formulaire reste désactivé. */
export const CONTACT = {
  email: '',
  telephone: '',
  adresse: 'Institut Supérieur d\'Informatique, 2 rue Abou Raïhan El Bayrouni, 2080 Ariana, Tunisie',
  /** Ex. : { nom: 'Facebook', url: 'https://…' } — pages officielles du laboratoire uniquement. */
  reseaux: [] as { nom: string; url: string }[]
};

/** Page de contact (cahier des charges §3.9). Le message est préparé dans la messagerie du visiteur. */
@Component({
  selector: 'app-contact',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
<div class="container">
  <div class="page-header"><div><h1 class="page-title">Contact</h1><p class="page-subtitle">Écrire au laboratoire ou venir nous voir.</p></div></div>
  <div class="layout">
    <form #form="ngForm" (ngSubmit)="send()">
      <label>Nom <input class="input-modern" name="nom" [(ngModel)]="m.nom" required></label>
      <label>E-mail <input class="input-modern" type="email" name="email" [(ngModel)]="m.email" required email></label>
      <label>Sujet <input class="input-modern" name="sujet" [(ngModel)]="m.sujet" required></label>
      <label>Message <textarea class="input-modern" name="message" rows="6" [(ngModel)]="m.message" required></textarea></label>
      <button class="btn-primary-modern" type="submit" [disabled]="form.invalid || !contact.email">Ouvrir dans ma messagerie</button>
      <p class="muted" *ngIf="!contact.email">L'adresse e-mail du laboratoire n'est pas encore renseignée.</p>
    </form>
    <div>
      <h2>Adresse</h2>
      <p>{{ contact.adresse }}</p>
      <p *ngIf="contact.telephone">Téléphone : {{ contact.telephone }}</p>
      <p *ngIf="contact.email">E-mail : <a [href]="'mailto:' + contact.email">{{ contact.email }}</a></p>
      <p *ngIf="contact.reseaux.length"><a *ngFor="let r of contact.reseaux" [href]="r.url" target="_blank" rel="noopener" style="margin-right: 16px">{{ r.nom }}</a></p>
      <iframe [src]="map" title="Carte : Institut Supérieur d'Informatique, Ariana" loading="lazy" referrerpolicy="no-referrer"></iframe>
    </div>
  </div>
</div>`,
  styles: [`
    .layout { display: grid; grid-template-columns: repeat(auto-fit, minmax(300px, 1fr)); gap: 28px; }
    form { display: flex; flex-direction: column; gap: 14px; background: #fff; padding: 22px; border: 1px solid var(--color-border); border-radius: var(--radius-lg); }
    label { display: flex; flex-direction: column; gap: 6px; font-weight: 600; font-size: 14px; }
    h2 { font-size: 18px; margin-top: 0; }
    iframe { width: 100%; height: 300px; border: 0; border-radius: var(--radius-lg); }
  `]
})
export class ContactComponent {
  readonly contact = CONTACT;
  readonly map: SafeResourceUrl;
  m = { nom: '', email: '', sujet: '', message: '' };

  constructor(sanitizer: DomSanitizer) {
    // URL construite à partir d'une constante du code, jamais d'une saisie.
    this.map = sanitizer.bypassSecurityTrustResourceUrl(
      'https://maps.google.com/maps?output=embed&q=' + encodeURIComponent('Institut Supérieur d\'Informatique Ariana'));
  }

  send(): void {
    const body = `${this.m.message}\n\n${this.m.nom} (${this.m.email})`;
    window.location.href = `mailto:${this.contact.email}?subject=${encodeURIComponent(this.m.sujet)}&body=${encodeURIComponent(body)}`;
  }
}
