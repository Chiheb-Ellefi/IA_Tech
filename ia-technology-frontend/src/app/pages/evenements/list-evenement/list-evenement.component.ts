import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { EvenementService } from '../../../services/evenement.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { Evenement } from '../../../models/evenement.model';
import { LABEL_TYPE_EVENEMENT } from '../../../models/referentiels';

@Component({
  selector: 'app-list-evenement',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './list-evenement.component.html',
  styleUrls: ['./list-evenement.component.scss']
})
export class ListEvenementComponent implements OnInit {
  evenements: Evenement[] = [];
  isLoading = true;
  readonly types = LABEL_TYPE_EVENEMENT;

  constructor(private service: EvenementService, private auth: AuthService, private toast: ToastService) {}

  get canEdit(): boolean { return this.auth.isAdmin() || this.auth.isModerator(); }
  /** Un modérateur n'a pas accès à /admin : il utilise le même formulaire sous /moderateur. */
  get base(): string { return this.auth.isAdmin() ? '/admin' : '/moderateur'; }
  get aVenir(): Evenement[] { return this.evenements.filter(e => e.statut !== 'TERMINE'); }
  get passes(): Evenement[] { return this.evenements.filter(e => e.statut === 'TERMINE'); }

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
