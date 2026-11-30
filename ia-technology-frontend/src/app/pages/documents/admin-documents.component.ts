import { Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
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

  load(): void { this.service.list(this.statut).subscribe(d => this.documents = d); }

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
    this.service.upload(this.fichiers, this.type, this.ficheType, this.ficheId ?? undefined).subscribe({
      next: r => {
        this.resultats = r.resultats;
        this.fichiers = [];
        this.envoi = false;
        this.load();
      },
      error: () => this.envoi = false
    });
  }
}
