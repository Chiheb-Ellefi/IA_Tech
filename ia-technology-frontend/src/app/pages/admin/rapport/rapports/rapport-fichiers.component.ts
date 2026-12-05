import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService } from '../../../../services/auth.service';
import { RapportService } from '../../../../services/rapport.service';
import { ToastService } from '../../../../services/toast.service';
import { RapportVersion } from '../../../../models/rapport.model';

interface DownloadHistoryEntry {
  fichier: string;
  format: string;
  date: string;
  utilisateur?: string;
}

@Component({
  selector: 'app-rapport-fichiers',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './rapport-fichiers.component.html',
  styleUrls: ['../../../../shared/admin-ui.scss', './rapport-fichiers.component.scss']
})
export class RapportFichiersComponent implements OnInit {
  year = new Date().getFullYear() - 1;
  years = [2026, 2025, 2024, 2023];

  format: 'docx' | 'pdf' | 'xlsx' = 'docx';
  isFinal = false;
  withCin = false;
  generating = false;

  versions: RapportVersion[] = [];
  downloadHistory: DownloadHistoryEntry[] = [];

  readonly csvTables = [
    { code: 'corps_a', label: 'Corps A' },
    { code: 'corps_b', label: 'Corps B' },
    { code: 'doctorants', label: 'Doctorants' },
    { code: 'cadres', label: 'Cadres' },
    { code: 'masteriens', label: 'Mastériens' },
    { code: 'publications_impactees', label: 'Publications impactées' },
    { code: 'ouvrages_chapitres', label: 'Ouvrages & chapitres' },
    { code: 'theses_soutenues', label: 'Thèses soutenues' },
    { code: 'masters_soutenus', label: 'Mastères soutenus' },
    { code: 'seminaires', label: 'Séminaires' },
    { code: 'conventions', label: 'Conventions' },
    { code: 'projets', label: 'Projets' },
    { code: 'budget', label: 'Budget' }
  ];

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
      this.loadVersions();
    });
  }

  loadVersions(): void {
    this.rapportService.getVersions(this.year).subscribe({
      next: v => (this.versions = v),
      error: () => this.toast.showError('Erreur chargement versions')
    });
    if (this.auth.isSuperAdmin()) {
      this.loadDownloads();
    }
  }

  loadDownloads(): void {
    this.rapportService.getDownloads(this.year).subscribe({
      next: rows => {
        this.downloadHistory = rows.map(r => ({
          fichier: r.nomFichier,
          format: r.format,
          date: new Date(r.telechargeLe).toLocaleString(),
          utilisateur: r.utilisateur
        }));
      },
      error: () => {}
    });
  }

  generate(): void {
    this.generating = true;
    this.rapportService.generate(this.year, this.format, this.isFinal, this.withCin).subscribe({
      next: v => {
        this.generating = false;
        this.toast.showSuccess(`Rapport généré : ${v.nomFichier}`);
        this.loadVersions();
      },
      error: err => {
        this.generating = false;
        this.toast.showError(err?.error?.message || 'Génération refusée');
      }
    });
  }

  download(v: RapportVersion, fmt: 'docx' | 'pdf' | 'zip'): void {
    this.rapportService.downloadVersionBlob(v.id, fmt).subscribe({
      next: blob => {
        const base = v.nomFichier.replace(/\.[^.]+$/, '');
        const filename = `${base}.${fmt}`;
        this.triggerSave(blob, filename);
        if (this.auth.isSuperAdmin()) {
          this.loadDownloads();
        } else {
          this.downloadHistory.unshift({
            fichier: filename,
            format: fmt.toUpperCase(),
            date: new Date().toLocaleTimeString()
          });
        }
      },
      error: () => this.toast.showError(`Échec téléchargement ${fmt.toUpperCase()}`)
    });
  }

  downloadCsv(code: string): void {
    this.rapportService.downloadTableCsvBlob(this.year, code, this.withCin).subscribe({
      next: blob => {
        const filename = `LIMTIC_${this.year}_${code}.csv`;
        this.triggerSave(blob, filename);
        this.downloadHistory.unshift({
          fichier: filename,
          format: 'CSV',
          date: new Date().toLocaleTimeString()
        });
      },
      error: () => this.toast.showError(`Échec export CSV ${code}`)
    });
  }

  private triggerSave(blob: Blob, filename: string): void {
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    a.click();
    URL.revokeObjectURL(url);
  }

  formatSize(bytes: number): string {
    if (!bytes) return '0 o';
    if (bytes < 1024) return `${bytes} o`;
    return `${(bytes / 1024).toFixed(1)} Ko`;
  }
}
