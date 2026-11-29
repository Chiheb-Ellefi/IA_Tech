import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { AdminService, ImportType } from '../../../services/admin.service';
import { ToastService } from '../../../services/toast.service';
import { ImportResult } from '../../../models/admin.model';

interface Etape {
  type: ImportType;
  titre: string;
  fichier: string;
  description: string;
  file: File | null;
  loading: boolean;
  result: ImportResult | null;
}

@Component({
  selector: 'app-import-donnees',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './import-donnees.component.html',
  styleUrls: ['./import-donnees.component.scss']
})
export class ImportDonneesComponent {
  // Ordre conseillé : les membres d'abord, car les publications, thèses et mastères y rattachent leurs auteurs / encadrants.
  etapes: Etape[] = [
    { type: 'membres', titre: '1. Membres', fichier: 'membres.csv',
      description: 'Enseignants-chercheurs (corps A/B), cadres, doctorants, mastériens + établissements.', file: null, loading: false, result: null },
    { type: 'publications', titre: '2. Publications', fichier: 'publications.csv',
      description: 'Publications impactées, chapitres et ouvrages ; auteurs rattachés aux fiches membres.', file: null, loading: false, result: null },
    { type: 'theses', titre: '3. Thèses soutenues', fichier: 'theses.csv',
      description: 'Thèses de doctorat soutenues avec leurs encadrants.', file: null, loading: false, result: null },
    { type: 'masters', titre: '4. Mastères soutenus', fichier: 'masters_soutenus.csv',
      description: 'Mastères de recherche soutenus avec leurs encadrants.', file: null, loading: false, result: null },
    { type: 'evenements', titre: '5. Événements', fichier: 'evenements.csv',
      description: 'Séminaires, journées et ateliers organisés.', file: null, loading: false, result: null }
  ];

  constructor(private admin: AdminService, private toast: ToastService) {}

  onFile(e: Etape, event: Event): void {
    const input = event.target as HTMLInputElement;
    e.file = input.files && input.files.length ? input.files[0] : null;
    e.result = null;
  }

  importer(e: Etape): void {
    if (!e.file) return;
    e.loading = true;
    this.admin.importCsv(e.type, e.file).subscribe({
      next: r => {
        e.result = r;
        e.loading = false;
        this.toast.showSuccess(`${e.titre} : ${r.crees} créé(s), ${r.misAJour} mis à jour`);
      },
      error: err => {
        e.loading = false;
        this.toast.showError(err.error?.message || 'Import impossible (fichier invalide ?)');
      }
    });
  }
}
