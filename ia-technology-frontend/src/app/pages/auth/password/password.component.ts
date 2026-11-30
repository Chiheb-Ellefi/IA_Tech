import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService } from '../../../services/auth.service';

/** Mot de passe oublié (sans jeton) puis choix du nouveau mot de passe (jeton après « # » dans l'URL). */
@Component({
  selector: 'app-password',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <main class="container">
      <form class="form-card" (ngSubmit)="submit()">
        <h1 class="page-title">{{ token ? 'Nouveau mot de passe' : 'Mot de passe oublié' }}</h1>

        <div class="form-group-field" *ngIf="!token">
          <label class="form-label" for="email">Adresse e-mail du compte</label>
          <input id="email" name="email" type="email" required email class="form-control" [(ngModel)]="email">
        </div>
        <ng-container *ngIf="token">
          <div class="form-group-field">
            <label class="form-label" for="pw">Nouveau mot de passe (8 caractères au moins)</label>
            <input id="pw" name="pw" type="password" autocomplete="new-password" class="form-control" [(ngModel)]="password">
          </div>
          <div class="form-group-field">
            <label class="form-label" for="pw2">Confirmer le mot de passe</label>
            <input id="pw2" name="pw2" type="password" autocomplete="new-password" class="form-control" [(ngModel)]="confirmation">
          </div>
        </ng-container>

        <p role="status" *ngIf="message">{{ message }}</p>
        <p role="alert" class="form-error-text" *ngIf="error">{{ error }}</p>
        <button type="submit" class="btn-primary-modern" [disabled]="busy || !ready">
          {{ token ? 'Enregistrer' : 'Recevoir un lien' }}
        </button>
        <p><a routerLink="/login">Retour à la connexion</a></p>
      </form>
    </main>`,
  styles: [`form { max-width: 460px; margin: 40px auto; }`]
})
export class PasswordComponent implements OnInit {
  token = '';
  email = '';
  password = '';
  confirmation = '';
  message = '';
  error = '';
  busy = false;

  constructor(private auth: AuthService, private route: ActivatedRoute) {}

  ngOnInit(): void {
    this.route.fragment.subscribe(fragment => this.token = fragment ?? '');
  }

  get ready(): boolean {
    return this.token ? this.password.length >= 8 && !!this.confirmation : /^\S+@\S+$/.test(this.email.trim());
  }

  submit(): void {
    this.message = this.error = '';
    if (!this.ready) return;
    if (this.token && this.password !== this.confirmation) {
      this.error = 'Les deux mots de passe sont différents.';
      return;
    }
    this.busy = true;
    const request$ = this.token ? this.auth.resetPassword(this.token, this.password)
                                : this.auth.forgotPassword(this.email.trim());
    request$.subscribe({
      next: r => { this.busy = false; this.message = r.message; this.password = this.confirmation = ''; },
      error: err => { this.busy = false; this.error = err.error?.message || 'Demande impossible pour le moment.'; }
    });
  }
}
