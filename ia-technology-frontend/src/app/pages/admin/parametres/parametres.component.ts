import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { SiteSettingsService } from '../../../services/site-settings.service';
import { ToastService } from '../../../services/toast.service';

/** Paramètres globaux du site (§4.3.6), réservés au super-administrateur. */
@Component({
  selector: 'app-parametres',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
  <div class="admin-page">
    <div class="page-header"><div>
      <h1 class="page-title">Paramètres du site</h1>
      <p class="page-subtitle">Identité, thème, référencement, coordonnées et serveur d'e-mail.</p>
    </div></div>
    <form class="form-card" style="max-width:none" *ngIf="p" (ngSubmit)="save()">
      <div class="form-section-label" style="margin-top:0">Identité et thème</div>
      <div class="form-row-2">
        <div class="form-group-field"><label class="form-label" for="p-nom">Nom du laboratoire</label>
          <input id="p-nom" name="nomLabo" class="form-control" [(ngModel)]="p.nomLabo" maxlength="150" placeholder="LIMTIC"></div>
        <div class="form-group-field"><label class="form-label" for="p-couleur">Couleur principale</label>
          <input id="p-couleur" name="couleur" type="color" class="form-control" style="height:42px" [(ngModel)]="p.couleurPrincipale"></div>
      </div>
      <div class="form-group-field"><label class="form-label" for="p-desc">Présentation courte (pied de page)</label>
        <textarea id="p-desc" name="description" rows="2" class="form-control" [(ngModel)]="p.description" maxlength="500"></textarea></div>
      <div class="form-group-field"><label class="form-label" for="p-logo">Adresse du logo</label>
        <input id="p-logo" name="logoUrl" class="form-control" [(ngModel)]="p.logoUrl" placeholder="assets/logos/limtic.png ou https://…"></div>

      <div class="form-section-label">Référencement (SEO)</div>
      <div class="form-group-field"><label class="form-label" for="p-seo-t">Titre du site (onglet du navigateur)</label>
        <input id="p-seo-t" name="seoTitre" class="form-control" [(ngModel)]="p.seoTitre" maxlength="150"></div>
      <div class="form-group-field"><label class="form-label" for="p-seo-d">Description</label>
        <textarea id="p-seo-d" name="seoDescription" rows="2" class="form-control" [(ngModel)]="p.seoDescription" maxlength="300"></textarea></div>
      <div class="form-group-field"><label class="form-label" for="p-seo-k">Mots-clés (séparés par des virgules)</label>
        <input id="p-seo-k" name="seoMotsCles" class="form-control" [(ngModel)]="p.seoMotsCles" maxlength="300"></div>
      <p class="form-hint">Chaque page a en plus son propre titre (« Publications — nom du site »…).</p>

      <div class="form-section-label">Coordonnées (page Contact)</div>
      <div class="form-row-2">
        <div class="form-group-field"><label class="form-label" for="p-mail">E-mail du laboratoire (reçoit les messages)</label>
          <input id="p-mail" name="contactEmail" type="email" class="form-control" [(ngModel)]="p.contactEmail"></div>
        <div class="form-group-field"><label class="form-label" for="p-tel">Téléphone</label>
          <input id="p-tel" name="contactTelephone" class="form-control" [(ngModel)]="p.contactTelephone" placeholder="+216 …"></div>
      </div>
      <div class="form-group-field"><label class="form-label" for="p-adr">Adresse postale</label>
        <input id="p-adr" name="contactAdresse" class="form-control" [(ngModel)]="p.contactAdresse"></div>
      <div class="form-group-field"><label class="form-label" for="p-res">Réseaux sociaux (une ligne « Nom|https://… »)</label>
        <textarea id="p-res" name="reseaux" rows="3" class="form-control" [(ngModel)]="p.reseaux" placeholder="Facebook|https://www.facebook.com/…"></textarea></div>

      <div class="form-section-label">Intelligence artificielle externe</div>
      <label class="form-check-line"><input type="checkbox" name="ia" [(ngModel)]="p.iaExterneActive">
        Autoriser Groq (service en ligne) à résumer les PDF des publications <strong>publiques</strong></label>
      <p class="form-hint">Désactivé par défaut (cahier des charges §23.3). Les documents non publics ne sont jamais envoyés.
        Chaque résumé produit est étiqueté « génératif » et doit être relu avant l'enregistrement.</p>

      <div class="form-section-label">Serveur d'e-mail (SMTP)</div>
      <p class="form-hint">Utilisé pour le mot de passe oublié, le formulaire de contact, les relances du rapport et les e-mails de test.
        État : <strong>{{ p.emailConfigure ? 'configuré' : 'non configuré' }}</strong>.</p>
      <div class="form-row-3">
        <div class="form-group-field"><label class="form-label" for="p-host">Serveur</label>
          <input id="p-host" name="smtpHost" class="form-control" [(ngModel)]="p.smtpHost" placeholder="smtp.exemple.tn"></div>
        <div class="form-group-field"><label class="form-label" for="p-port">Port</label>
          <input id="p-port" name="smtpPort" type="number" class="form-control" [(ngModel)]="p.smtpPort" placeholder="587"></div>
        <label class="form-check-line" style="align-self:end"><input type="checkbox" name="tls" [(ngModel)]="p.smtpStarttls"> Chiffrement STARTTLS</label>
      </div>
      <div class="form-row-3">
        <div class="form-group-field"><label class="form-label" for="p-user">Utilisateur</label>
          <input id="p-user" name="smtpUtilisateur" class="form-control" autocomplete="off" [(ngModel)]="p.smtpUtilisateur"></div>
        <div class="form-group-field"><label class="form-label" for="p-pw">Mot de passe {{ p.smtpMotDePasseDefini ? '(enregistré : laisser vide pour le garder)' : '' }}</label>
          <input id="p-pw" name="smtpMotDePasse" type="password" class="form-control" autocomplete="new-password" [(ngModel)]="motDePasse"></div>
        <div class="form-group-field"><label class="form-label" for="p-from">Adresse d'expédition</label>
          <input id="p-from" name="smtpExpediteur" type="email" class="form-control" [(ngModel)]="p.smtpExpediteur"></div>
      </div>
      <label class="form-check-line" *ngIf="p.smtpMotDePasseDefini"><input type="checkbox" name="eff" [(ngModel)]="effacer"> Effacer le mot de passe enregistré</label>

      <p role="alert" class="form-error-text" *ngIf="error">{{ error }}</p>
      <div class="form-actions">
        <button type="button" class="btn-secondary-modern" (click)="test()" [disabled]="busy">Envoyer un e-mail de test</button>
        <button type="submit" class="btn-primary-modern" [disabled]="busy">Enregistrer</button>
      </div>
    </form>
  </div>`
})
export class ParametresComponent implements OnInit {
  p: any = null;
  motDePasse = '';
  effacer = false;
  busy = false;
  error = '';

  constructor(private settings: SiteSettingsService, private toast: ToastService) {}

  ngOnInit(): void {
    this.settings.adminGet().subscribe({
      next: p => this.p = { ...p, couleurPrincipale: p.couleurPrincipale || '#10357A', smtpStarttls: p.smtpStarttls !== false },
      error: () => this.error = 'Impossible de charger les paramètres.'
    });
  }

  save(): void {
    this.busy = true;
    this.error = '';
    this.settings.save({ ...this.p, smtpMotDePasse: this.motDePasse, effacerMotDePasse: this.effacer }).subscribe({
      next: p => { this.p = { ...p, smtpStarttls: p.smtpStarttls !== false }; this.motDePasse = ''; this.effacer = false; this.busy = false; this.toast.showSuccess('Paramètres enregistrés'); },
      error: err => { this.busy = false; this.error = err.error?.message || 'Enregistrement impossible.'; }
    });
  }

  test(): void {
    this.busy = true;
    this.settings.testEmail().subscribe({
      next: r => { this.busy = false; this.toast.showSuccess(r.message); },
      error: err => { this.busy = false; this.error = err.error?.message || "Échec de l'envoi."; }
    });
  }
}
