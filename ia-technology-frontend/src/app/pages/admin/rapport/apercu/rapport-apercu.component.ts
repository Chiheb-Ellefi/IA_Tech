import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService } from '../../../../services/auth.service';
import { RapportService } from '../../../../services/rapport.service';
import { ToastService } from '../../../../services/toast.service';
import { ReportPreview } from '../../../../models/rapport.model';

@Component({
  selector: 'app-rapport-apercu',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './rapport-apercu.component.html',
  styleUrls: ['../../../../shared/admin-ui.scss', './rapport-apercu.component.scss']
})
export class RapportApercuComponent implements OnInit {
  year = new Date().getFullYear() - 1;
  years = [2026, 2025, 2024, 2023];
  withCin = false;
  preview: ReportPreview | null = null;
  loading = false;

  constructor(
    private route: ActivatedRoute,
    private rapportService: RapportService,
    private toast: ToastService,
    public auth: AuthService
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
    this.rapportService.getPreview(this.year, this.withCin).subscribe({
      next: p => { this.preview = p; this.loading = false; },
      error: () => { this.loading = false; this.toast.showError('Erreur chargement aperçu'); }
    });
  }

  downloadCsv(code: string): void {
    this.rapportService.downloadTableCsvBlob(this.year, code, this.withCin).subscribe({
      next: blob => {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `LIMTIC_${this.year}_${code}.csv`;
        a.click();
        URL.revokeObjectURL(url);
      },
      error: () => this.toast.showError('Erreur export CSV')
    });
  }

  objectKeys(obj: any): string[] {
    return obj ? Object.keys(obj) : [];
  }
}
