import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { DocumentSearchService } from '../../services/document-search.service';
import { DocumentDetail, DocumentRow, TYPES_DOCUMENT } from '../../models/document.model';

@Component({
  selector: 'app-fiche-document',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './fiche-document.component.html',
  styleUrls: ['./documents.scss']
})
export class FicheDocumentComponent implements OnInit {
  readonly types = TYPES_DOCUMENT;
  doc: DocumentDetail | null = null;
  similaires: DocumentRow[] = [];
  introuvable = false;
  copie = false;
  resumeActif = 0;

  constructor(private service: DocumentSearchService, private route: ActivatedRoute) {}

  ngOnInit(): void {
    this.route.paramMap.subscribe(p => {
      const id = Number(p.get('id'));
      this.doc = null;
      this.similaires = [];
      this.introuvable = false;
      this.resumeActif = 0;
      this.service.get(id).subscribe({
        next: d => {
          this.doc = d;
          this.service.similar(id).subscribe(s => this.similaires = s);
        },
        error: () => this.introuvable = true
      });
    });
  }

  download(): void {
    this.service.fileLink(this.doc!.id).subscribe(r => window.location.assign(this.service.absolute(r.url)));
  }

  openPage(page: number): void {
    this.service.fileLink(this.doc!.id).subscribe(r => {
      window.open(`${this.service.absolute(r.url)}&apercu=true#page=${page}`, '_blank', 'noopener');
    });
  }

  downloadAnnexe(annexe: { id: number; nom_origine: string }): void {
    this.service.downloadAnnexe(this.doc!.id, annexe.id).subscribe(blob => {
      const link = document.createElement('a');
      link.href = URL.createObjectURL(blob);
      link.download = annexe.nom_origine;
      link.click();
      URL.revokeObjectURL(link.href);
    });
  }

  copier(): void {
    const d = this.doc!;
    const ref = `${d.auteurs.filter(a => a.role === 'auteur').map(a => a.nom).join(', ')} (${d.annee ?? 's.d.'}). ${d.titre}.`
      + (d.venue ? ` ${d.venue}.` : '') + (d.doi ? ` https://doi.org/${d.doi}` : '');
    navigator.clipboard.writeText(ref).then(() => this.copie = true);
  }

  bibtex(): void {
    const link = document.createElement('a');
    link.href = URL.createObjectURL(new Blob([this.doc!.bibtex], { type: 'application/x-bibtex' }));
    link.download = `document-${this.doc!.id}.bib`;
    link.click();
    URL.revokeObjectURL(link.href);
  }
}
