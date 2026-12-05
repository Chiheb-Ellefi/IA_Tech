import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { PublicationService } from '../../../services/publication.service';
import { AiService } from '../../../services/ai.service';
import { DocumentSearchService } from '../../../services/document-search.service';
import { Publication } from '../../../models/publication.model';
import { DocumentRow } from '../../../models/document.model';

@Component({
  selector: 'app-detail-publication',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './detail-publication.component.html',
  styleUrls: ['./detail-publication.component.scss']
})
export class DetailPublicationComponent implements OnInit {
  publication: Publication | null = null;
  recommendedPublications: Publication[] = [];
  linkedDocuments: DocumentRow[] = [];
  isLoading = true;

  constructor(
    private route: ActivatedRoute,
    private publicationService: PublicationService,
    private aiService: AiService,
    private docSearch: DocumentSearchService
  ) {}

  ngOnInit(): void {
    this.route.paramMap.subscribe(params => {
      const id = params.get('id');
      if (id) {
        this.isLoading = true;
        this.linkedDocuments = [];
        this.publicationService.getById(+id).subscribe({
          next: (data) => {
            this.publication = data;
            this.isLoading = false;
            this.docSearch.byFiche('publication', +id).subscribe({
              next: docs => this.linkedDocuments = docs,
              error: () => {}
            });
            // Fetch recommendations directly from AI Service
            this.aiService.recommendPublications(this.publication.id!).subscribe({
              next: (aiData) => {
                if (aiData.recommendedIds && aiData.recommendedIds.length > 0) {
                  this.fetchRecommendedPublications(aiData.recommendedIds);
                }
              },
              error: (err) => console.error("Could not fetch recommendations", err)
            });
          },
          error: () => this.isLoading = false
        });
      }
    });
  }

  downloadDocument(doc: DocumentRow): void {
    this.docSearch.fileLink(doc.id).subscribe({
      next: res => window.open(this.docSearch.absolute(res.url), '_blank', 'noopener'),
      error: () => {}
    });
  }

  fetchRecommendedPublications(ids: string[]): void {
    this.recommendedPublications = [];
    ids.forEach(recId => {
      this.publicationService.getById(+recId).subscribe({
        next: pub => { if (pub) this.recommendedPublications.push(pub); },
        error: () => {} // stale id in the AI index: just skip it
      });
    });
  }

  getBadgeColor(type: string): string {
    switch (type) {
      case 'ARTICLE': return 'bg-primary';
      case 'THESE': return 'bg-success';
      case 'RAPPORT': return 'bg-warning text-dark';
      case 'CONFERENCE': return 'bg-info text-dark';
      default: return 'bg-secondary';
    }
  }

  downloadPdf(publication: Publication): void {
    if (publication.fichierUrl) {
      window.open(publication.fichierUrl, '_blank');
    }
  }
}
