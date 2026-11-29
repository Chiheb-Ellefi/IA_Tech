import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { RapportService } from '../../../../services/rapport.service';
import { ToastService } from '../../../../services/toast.service';
import { CheckItem, ReportChecks } from '../../../../models/rapport.model';

@Component({
  selector: 'app-rapport-controles',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './rapport-controles.component.html',
  styleUrls: ['../../../../shared/admin-ui.scss', './rapport-controles.component.scss']
})
export class RapportControlesComponent implements OnInit {
  year = new Date().getFullYear() - 1;
  years = [2026, 2025, 2024, 2023];
  checks: ReportChecks | null = null;
  loading = false;

  constructor(
    private route: ActivatedRoute,
    private rapportService: RapportService,
    private toast: ToastService
  ) {}

  ngOnInit(): void {
    this.route.queryParamMap.subscribe(qp => {
      const y = Number(qp.get('year'));
      if (y) this.year = y;
      this.load();
    });
  }

  load(): void {
    this.loading = true;
    this.rapportService.getChecks(this.year).subscribe({
      next: res => { this.checks = res; this.loading = false; },
      error: () => { this.loading = false; this.toast.showError('Erreur chargement contrôles'); }
    });
  }

  linkFor(item: CheckItem): { route: string; queryParams?: Record<string, any> } {
    switch (item.entite) {
      case 'StructureIdentite': return { route: '/admin/rapport/saisie', queryParams: { year: this.year, tab: 'identite' } };
      case 'TexteRapport': return { route: '/admin/rapport/saisie', queryParams: { year: this.year, tab: 'resume' } };
      case 'LigneBudget': return { route: '/admin/rapport/saisie', queryParams: { year: this.year, tab: 'budget' } };
      case 'These': return { route: '/admin/rapport/saisie', queryParams: { year: this.year, tab: 'theses' } };
      case 'MasterSoutenu': return { route: '/admin/rapport/saisie', queryParams: { year: this.year, tab: 'masters' } };
      case 'Convention': return { route: '/admin/rapport/saisie', queryParams: { year: this.year, tab: 'conventions' } };
      case 'Publication':
        return item.entiteId
          ? { route: `/admin/publications/editer/${item.entiteId}` }
          : { route: '/admin/publications' };
      case 'Chercheur':
      case 'Doctorant':
      case 'Masterien':
        return { route: '/admin/membres' };
      default:
        return { route: '/admin/rapport/saisie', queryParams: { year: this.year } };
    }
  }
}
