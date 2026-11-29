import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AdminService } from '../../../services/admin.service';
import { ChercheurService } from '../../../services/chercheur.service';
import { EtudiantService } from '../../../services/etudiant.service';
import { ToastService } from '../../../services/toast.service';
import { MembreAdmin } from '../../../models/admin.model';
import { LABEL_TYPE_MEMBRE } from '../../../models/referentiels';

type Filtre = 'TOUS' | MembreAdmin['type'];

@Component({
  selector: 'app-membres-admin',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './membres-admin.component.html',
  styleUrls: ['./membres-admin.component.scss']
})
export class MembresAdminComponent implements OnInit {
  membres: MembreAdmin[] = [];
  isLoading = true;
  filtre: Filtre = 'TOUS';
  recherche = '';
  afficherCin = false;
  readonly labels = LABEL_TYPE_MEMBRE;
  readonly onglets: { value: Filtre; label: string }[] = [
    { value: 'TOUS', label: 'Tous' },
    { value: 'ENSEIGNANT_CHERCHEUR', label: 'Enseignants-chercheurs' },
    { value: 'CADRE_ASSISTANT', label: 'Cadres équiv. assistant' },
    { value: 'DOCTORANT', label: 'Doctorants' },
    { value: 'MASTERIEN', label: 'Mastériens' }
  ];

  constructor(
    private admin: AdminService,
    private chercheurService: ChercheurService,
    private etudiantService: EtudiantService,
    private toast: ToastService
  ) {}

  ngOnInit(): void { this.load(); }

  load(): void {
    this.isLoading = true;
    this.admin.membres().subscribe({
      next: m => { this.membres = m; this.isLoading = false; },
      error: () => { this.isLoading = false; }
    });
  }

  count(f: Filtre): number {
    return f === 'TOUS' ? this.membres.length : this.membres.filter(m => m.type === f).length;
  }

  get filtres(): MembreAdmin[] {
    const q = this.recherche.trim().toLowerCase();
    return this.membres.filter(m =>
      (this.filtre === 'TOUS' || m.type === this.filtre) &&
      (!q || `${m.nom} ${m.prenom} ${m.etablissement || ''} ${m.grade || ''}`.toLowerCase().includes(q)));
  }

  /** Le CIN est une donnée sensible : masqué par défaut (07••••77), affiché à la demande. */
  cin(m: MembreAdmin): string {
    if (!m.cin) return '—';
    if (this.afficherCin) return m.cin;
    return m.cin.length > 4 ? m.cin.slice(0, 2) + '••••' + m.cin.slice(-2) : '••••';
  }

  editLink(m: MembreAdmin): string[] {
    if (m.type === 'DOCTORANT') return ['/admin/doctorants/editer', String(m.id)];
    if (m.type === 'MASTERIEN') return ['/admin/masteriens/editer', String(m.id)];
    return ['/admin/chercheurs/editer', String(m.id)];
  }

  supprimer(m: MembreAdmin): void {
    if (!confirm(`Supprimer définitivement ${m.prenom} ${m.nom} ?`)) return;
    const done = () => { this.toast.showSuccess('Membre supprimé'); this.load(); };
    if (m.type === 'DOCTORANT') this.etudiantService.delete('doctorants', m.id).subscribe(done);
    else if (m.type === 'MASTERIEN') this.etudiantService.delete('masteriens', m.id).subscribe(done);
    else this.chercheurService.delete(m.id).subscribe(done);
  }

  exporter(): void {
    this.admin.exportMembres().subscribe(blob => {
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'membres-limtic.csv';
      a.click();
      URL.revokeObjectURL(url);
    });
  }
}
