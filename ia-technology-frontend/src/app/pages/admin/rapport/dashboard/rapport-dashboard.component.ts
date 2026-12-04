import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { RapportService } from '../../../../services/rapport.service';
import { ToastService } from '../../../../services/toast.service';
import { Campagne, RegleRapport, ReportChecks, ReportSummary, StatutCampagne } from '../../../../models/rapport.model';

@Component({
  selector: 'app-rapport-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './rapport-dashboard.component.html',
  styleUrls: ['../../../../shared/admin-ui.scss', './rapport-dashboard.component.scss']
})
export class RapportDashboardComponent implements OnInit {
  year = new Date().getFullYear() - 1;
  years = [2026, 2025, 2024, 2023];

  campagne: Campagne | null = null;
  summary: ReportSummary | null = null;
  prevSummary: ReportSummary | null = null;
  checks: ReportChecks | null = null;
  regles: RegleRapport[] = [];

  loading = false;
  creatingCampagne = false;
  updatingStatus = false;

  readonly statuts: StatutCampagne[] = ['PREPARATION', 'SAISIE_OUVERTE', 'REVUE', 'CLOTUREE'];

  constructor(
    private rapportService: RapportService,
    private toast: ToastService
  ) {}

  ngOnInit(): void {
    this.loadAll();
  }

  onYearChange(): void {
    this.loadAll();
  }

  loadAll(): void {
    this.loading = true;
    this.campagne = null;

    this.rapportService.getCampagneByAnnee(this.year).subscribe({
      next: c => (this.campagne = c),
      error: () => (this.campagne = null)
    });

    this.rapportService.getSummary(this.year).subscribe({
      next: s => {
        this.summary = s;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.toast.showError('Erreur lors du chargement du récapitulatif');
      }
    });

    this.prevSummary = null;
    this.rapportService.getSummary(this.year - 1).subscribe({
      next: prev => (this.prevSummary = prev),
      error: () => (this.prevSummary = null)
    });

    this.rapportService.getChecks(this.year).subscribe({
      next: ch => (this.checks = ch),
      error: () => {}
    });

    this.rapportService.getRegles().subscribe({
      next: r => (this.regles = r),
      error: () => {}
    });
  }

  createCampagne(): void {
    this.creatingCampagne = true;
    this.rapportService.createCampagne(this.year).subscribe({
      next: c => {
        this.campagne = c;
        this.creatingCampagne = false;
        this.toast.showSuccess(`Campagne ${this.year} créée`);
        this.loadAll();
      },
      error: err => {
        this.creatingCampagne = false;
        this.toast.showError(err?.error?.message || 'Impossible de créer la campagne');
      }
    });
  }

  changeStatut(statut: StatutCampagne): void {
    this.updatingStatus = true;
    this.rapportService.updateCampagneStatus(this.year, statut).subscribe({
      next: c => {
        this.campagne = c;
        this.updatingStatus = false;
        this.toast.showSuccess(`Campagne ${this.year} passée à ${c.statut}`);
      },
      error: err => {
        this.updatingStatus = false;
        this.toast.showError(err?.error?.message || 'Erreur changement de statut');
      }
    });
  }

  saveRegle(r: RegleRapport): void {
    this.rapportService.updateRegle(r.cle, r.valeur).subscribe({
      next: () => {
        this.toast.showSuccess(`Règle "${r.cle}" enregistrée`);
        this.loadAll();
      },
      error: () => this.toast.showError('Erreur mise à jour règle')
    });
  }

  statutBadgeClass(statut?: StatutCampagne): string {
    switch (statut) {
      case 'CLOTUREE': return 'pill green';
      case 'REVUE': return 'pill amber';
      case 'SAISIE_OUVERTE': return 'pill';
      default: return 'pill gray';
    }
  }

  prevValue(rubIdx: number, ligneIdx: number): string {
    return this.prevSummary?.rubriques?.[rubIdx]?.lignes?.[ligneIdx]?.valeur ?? '—';
  }

  deltaLabel(rubIdx: number, ligneIdx: number, currentStr: string): string {
    const prevStr = this.prevSummary?.rubriques?.[rubIdx]?.lignes?.[ligneIdx]?.valeur;
    if (prevStr == null) return '—';
    const cur = Number(String(currentStr).replace(',', '.'));
    const prev = Number(String(prevStr).replace(',', '.'));
    if (Number.isNaN(cur) || Number.isNaN(prev)) return '—';
    const diff = cur - prev;
    if (diff === 0) return '0';
    return diff > 0 ? `+${diff}` : `${diff}`;
  }
}
