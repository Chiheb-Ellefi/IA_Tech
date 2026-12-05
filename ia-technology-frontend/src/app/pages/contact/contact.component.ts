import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, NgForm } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { SiteSettingsService } from '../../services/site-settings.service';
import { environment } from '../../../environments/environment';

const ADRESSE_PAR_DEFAUT = "Institut Supérieur d'Informatique, 2 rue Abou Raïhan El Bayrouni, 2080 Ariana, Tunisie";

/** Page de contact (§3.9) : formulaire envoyé par le serveur, avec captcha ; coordonnées issues des paramètres du site. */
@Component({
  selector: 'app-contact',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
<div class="container">
  <div class="page-header"><div><h1 class="page-title">Contact</h1><p class="page-subtitle">Écrire au laboratoire ou venir nous voir.</p></div></div>
  <div class="layout">
    <form #form="ngForm" (ngSubmit)="send(form)">
      <label>Nom <input class="input-modern" name="nom" [(ngModel)]="m.nom" required maxlength="100"></label>
      <label>E-mail <input class="input-modern" type="email" name="email" [(ngModel)]="m.email" required email maxlength="120"></label>
      <label>Sujet <input class="input-modern" name="sujet" [(ngModel)]="m.sujet" required maxlength="150"></label>
      <label>Message <textarea class="input-modern" name="message" rows="6" [(ngModel)]="m.message" required maxlength="5000"></textarea></label>
      <!-- Champ piège invisible : seuls les robots le remplissent. -->
      <input class="trap" name="site" [(ngModel)]="m.site" tabindex="-1" autocomplete="off" aria-hidden="true">
      <label>Vérification : combien font {{ captcha?.question?.replace(' = ?', '') || '…' }} ?
        <input class="input-modern" name="captcha" inputmode="numeric" [(ngModel)]="m.captchaReponse" required>
      </label>
      <button class="btn-primary-modern" type="submit" [disabled]="form.invalid || busy || !captcha">{{ busy ? 'Envoi…' : 'Envoyer' }}</button>
      <p role="status" *ngIf="sent">{{ sent }}</p>
      <p role="alert" class="error" *ngIf="error">{{ error }}</p>
    </form>
    <div>
      <h2>Adresse</h2>
      <p>{{ s.contactAdresse || adresse }}</p>
      <p *ngIf="s.contactTelephone">Téléphone : <a [href]="'tel:' + s.contactTelephone">{{ s.contactTelephone }}</a></p>
      <p *ngIf="s.contactEmail">E-mail : <a [href]="'mailto:' + s.contactEmail">{{ s.contactEmail }}</a></p>
      <p *ngIf="settings.reseaux.length"><a *ngFor="let r of settings.reseaux" [href]="r.url" target="_blank" rel="noopener" style="margin-right: 16px">{{ r.nom }}</a></p>
      <iframe [src]="map" title="Carte : Institut Supérieur d'Informatique, Ariana" loading="lazy" referrerpolicy="no-referrer"></iframe>
    </div>
  </div>
</div>`,
  styles: [`
    .layout { display: grid; grid-template-columns: repeat(auto-fit, minmax(300px, 1fr)); gap: 28px; }
    form { display: flex; flex-direction: column; gap: 14px; background: #fff; padding: 22px; border: 1px solid var(--color-border); border-radius: var(--radius-lg); }
    label { display: flex; flex-direction: column; gap: 6px; font-weight: 600; font-size: 14px; }
    .trap { position: absolute; left: -10000px; width: 1px; height: 1px; opacity: 0; }
    .error { color: #B42318; }
    h2 { font-size: 18px; margin-top: 0; }
    iframe { width: 100%; height: 300px; border: 0; border-radius: var(--radius-lg); }
  `]
})
export class ContactComponent implements OnInit {
  readonly adresse = ADRESSE_PAR_DEFAUT;
  readonly map: SafeResourceUrl;
  m = { nom: '', email: '', sujet: '', message: '', site: '', captchaReponse: '' };
  captcha: { question: string; token: string } | null = null;
  busy = false;
  sent = '';
  error = '';

  constructor(sanitizer: DomSanitizer, private http: HttpClient, public settings: SiteSettingsService) {
    // URL construite à partir d'une constante du code, jamais d'une saisie.
    this.map = sanitizer.bypassSecurityTrustResourceUrl(
      'https://maps.google.com/maps?output=embed&q=' + encodeURIComponent("Institut Supérieur d'Informatique Ariana"));
  }

  get s() { return this.settings.current; }

  ngOnInit(): void { this.newCaptcha(); }

  newCaptcha(): void {
    this.m.captchaReponse = '';
    this.http.get<{ question: string; token: string }>(`${environment.apiUrl}/public/captcha`).subscribe({
      next: c => this.captcha = c,
      error: () => this.error = 'Formulaire indisponible pour le moment : écrivez-nous directement.'
    });
  }

  send(form: NgForm): void {
    if (!this.captcha) return;
    this.busy = true;
    this.sent = this.error = '';
    const { captchaReponse, ...rest } = this.m;
    this.http.post<{ message: string }>(`${environment.apiUrl}/public/contact`,
      { ...rest, captchaReponse, captchaJeton: this.captcha.token }).subscribe({
      next: r => { this.busy = false; this.sent = r.message; form.resetForm(); this.m.site = ''; this.newCaptcha(); },
      error: err => { this.busy = false; this.error = err.error?.message || 'Envoi impossible.'; this.newCaptcha(); }
    });
  }
}
