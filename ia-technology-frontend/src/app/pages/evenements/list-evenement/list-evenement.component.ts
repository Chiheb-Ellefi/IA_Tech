import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { matches } from '../../../shared/public.util';
import { EvenementService } from '../../../services/evenement.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { Evenement } from '../../../models/evenement.model';
import { LABEL_TYPE_EVENEMENT } from '../../../models/referentiels';

@Component({
  selector: 'app-list-evenement',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './list-evenement.component.html',
  styleUrls: ['./list-evenement.component.scss']
})
export class ListEvenementComponent implements OnInit {
  evenements: Evenement[] = [];
  isLoading = true;
  recherche = '';
  filtreType = '';
  readonly types = LABEL_TYPE_EVENEMENT;

  constructor(private service: EvenementService, private auth: AuthService, private toast: ToastService, private router: Router) {}

  open(id: number | undefined, event: Event): void {
    if (event.target === event.currentTarget) this.router.navigate(['/evenements', id]);
  }

  get filtres(): Evenement[] {
    return this.evenements.filter(e => (!this.filtreType || e.type === this.filtreType) &&
      (!this.recherche || matches(this.recherche, e.titre, e.lieu, e.intervenants)));
  }

  get canEdit(): boolean { return this.auth.isAdmin() || this.auth.isModerator(); }
  /** Un modérateur n'a pas accès à /admin : il utilise le même formulaire sous /moderateur. */
  get base(): string { return this.auth.isAdmin() ? '/admin' : '/moderateur'; }
  get aVenir(): Evenement[] { return this.filtres.filter(e => e.statut !== 'TERMINE'); }
  get passes(): Evenement[] { return this.filtres.filter(e => e.statut === 'TERMINE'); }

  ngOnInit(): void { this.load(); }

  load(): void {
    this.isLoading = true;
    this.service.getAll().subscribe({
      next: l => { this.evenements = l; this.isLoading = false; },
      error: () => { this.isLoading = false; }
    });
  }

  supprimer(e: Evenement, ev: Event): void {
    ev.stopPropagation();
    if (!confirm(`Supprimer l'événement « ${e.titre} » ?`)) return;
    this.service.delete(e.id!).subscribe(() => { this.toast.showSuccess('Événement supprimé'); this.load(); });
  }
}
