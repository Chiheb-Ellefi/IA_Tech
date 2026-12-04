import { Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpEventType } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { DocumentSearchService } from '../../services/document-search.service';
import { ToastService } from '../../services/toast.service';
import { AdminDocument, STATUTS, TYPES_DOCUMENT, VISIBILITES } from '../../models/document.model';

@Component({
  selector: 'app-admin-documents',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './admin-documents.component.html',
  styleUrls: ['./documents.scss']
})
export class AdminDocumentsComponent implements OnInit, OnDestroy {
  readonly statuts = STATUTS;
  readonly types = TYPES_DOCUMENT;
  readonly visibilites = VISIBILITES;
  documents: AdminDocument[] = [];
  statut = '';
  type = 'ARTICLE';
  ficheType = '';
  ficheId: number | null = null;
  fiches: { id: number; libelle: string }[] = [];
  fichiers: File[] = [];
  resultats: any[] = [];
  envoi = false;
  progress: number | null = null;
  selected = new Set<number>();
  batchVisibility = 'INTERNE';
  private timer?: ReturnType<typeof setInterval>;

  constructor(private service: DocumentSearchService, private toast: ToastService) {}

  ngOnInit(): void {
    this.load();
    // Rafraîchit tant qu'un traitement est en cours
    this.timer = setInterval(() => {
      if (this.documents.some(d => d.statut === 'TELEVERSE' || d.statut === 'EN_TRAITEMENT')) this.load();
    }, 3000);
  }

  ngOnDestroy(): void { clearInterval(this.timer); }

  load(): void {
    this.service.list(this.statut).subscribe(d => {
      this.documents = d;
      const visibleIds = new Set(d.map(x => x.id));
      for (const id of this.selected) {
        if (!visibleIds.has(id)) this.selected.delete(id);
      }
    });
  }

  toggleAll(checked: boolean): void {
    this.selected.clear();
    if (checked) this.documents.forEach(d => this.selected.add(d.id));
  }

  toggleOne(id: number, checked: boolean): void {
    if (checked) this.selected.add(id);
    else this.selected.delete(id);
  }

  runBatch(action: 'publish' | 'withdraw' | 'reprocess' | 'visibility'): void {
    const ids = [...this.selected];
    if (!ids.length) return;
    const payload = action === 'visibility' ? { ids, action, visibilite: this.batchVisibility } : { ids, action };
    this.service.batch(payload).subscribe({
      next: res => {
        if (res.ok.length) this.toast.showSuccess(`${res.ok.length} document(s) traité(s).`);
        if (res.erreurs.length) this.toast.showError(`${res.erreurs.length} erreur(s) : ${res.erreurs[0].erreur}`);
        this.selected.clear();
        this.load();
      },
      error: err => this.toast.showError(err?.error?.detail || 'Action en lot impossible.')
    });
  }

  select(list: FileList | null): void { this.fichiers = Array.from(list ?? []); }

  drop(event: DragEvent): void {
    event.preventDefault();
    this.select(event.dataTransfer?.files ?? null);
  }

  loadFiches(): void {
    this.ficheId = null;
    this.fiches = [];
    if (this.ficheType) this.service.fiches(this.ficheType).subscribe(f => this.fiches = f);
  }

  upload(): void {
    this.envoi = true;
    this.progress = 0;
    this.service.uploadWithProgress(this.fichiers, this.type, this.ficheType, this.ficheId ?? undefined).subscribe({
      next: event => {
        if (event.type === HttpEventType.UploadProgress) {
          this.progress = event.total ? Math.round((event.loaded / event.total) * 100) : null;
        } else if (event.type === HttpEventType.Response) {
          this.resultats = event.body?.resultats || [];
          this.fichiers = [];
          this.envoi = false;
          this.progress = null;
          this.load();
        }
      },
      error: () => { this.envoi = false; this.progress = null; }
    });
  }
}
