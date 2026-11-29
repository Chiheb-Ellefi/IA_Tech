import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { EtablissementService } from '../../../services/etablissement.service';
import { ToastService } from '../../../services/toast.service';
import { Etablissement } from '../../../models/etablissement.model';

@Component({
  selector: 'app-gestion-etablissements',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './gestion-etablissements.component.html',
  styleUrls: ['./gestion-etablissements.component.scss']
})
export class GestionEtablissementsComponent implements OnInit {
  etablissements: Etablissement[] = [];
  isLoading = true;
  recherche = '';
  edition: Etablissement = { nom: '', universite: '', ville: '' };
  errorMessage = '';

  constructor(private service: EtablissementService, private toast: ToastService) {}

  ngOnInit(): void { this.load(); }

  load(): void {
    this.service.getAll().subscribe({
      next: e => { this.etablissements = e; this.isLoading = false; },
      error: () => { this.isLoading = false; }
    });
  }

  get filtres(): Etablissement[] {
    const q = this.recherche.trim().toLowerCase();
    return this.etablissements.filter(e => !q || `${e.nom} ${e.universite || ''} ${e.ville || ''}`.toLowerCase().includes(q));
  }

  modifier(e: Etablissement): void { this.edition = { ...e }; this.errorMessage = ''; window.scrollTo({ top: 0, behavior: 'smooth' }); }
  annuler(): void { this.edition = { nom: '', universite: '', ville: '' }; this.errorMessage = ''; }

  enregistrer(): void {
    if (!this.edition.nom.trim()) { this.errorMessage = 'Le nom est obligatoire.'; return; }
    const req = this.edition.id
      ? this.service.update(this.edition.id, this.edition)
      : this.service.create(this.edition);
    req.subscribe({
      next: () => { this.toast.showSuccess('Établissement enregistré'); this.annuler(); this.load(); },
      error: err => { this.errorMessage = err.error?.message || 'Erreur lors de l\'enregistrement.'; }
    });
  }

  supprimer(e: Etablissement): void {
    if (!confirm(`Supprimer « ${e.nom} » ?`)) return;
    this.service.delete(e.id!).subscribe({
      next: () => { this.toast.showSuccess('Établissement supprimé'); this.load(); },
      error: err => this.toast.showError(err.error?.message || 'Suppression impossible : établissement utilisé par des membres.')
    });
  }
}
