import { Component, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ReactiveFormsModule, FormControl } from '@angular/forms';
import { Subscription } from 'rxjs';
import { debounceTime, distinctUntilChanged } from 'rxjs/operators';
import { PublicationService } from '../../../services/publication.service';
import { DomaineService } from '../../../services/domaine.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { Publication } from '../../../models/publication.model';
import { Domaine } from '../../../models/domaine.model';
import { AiService } from '../../../services/ai.service';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';

@Component({
  selector: 'app-list-publication',
  standalone: true,
  imports: [CommonModule, RouterLink, ReactiveFormsModule],
  templateUrl: './list-publication.component.html',
  styleUrls: ['./list-publication.component.scss']
})
export class ListPublicationComponent implements OnInit, OnDestroy {
  publications: Publication[] = [];
  filteredPublications: Publication[] = [];
  domaines: Domaine[] = [];
  
  searchControl = new FormControl('');
  typeControl = new FormControl('');
  domaineControl = new FormControl('');
  
  isLoading = true;
  deleteModalOpen = false;
  publicationToDelete: Publication | null = null;
  isDeleting = false;
  
  // Autocomplete
  suggestions: string[] = [];
  showAutocomplete = false;
  
  private sub = new Subscription();

  constructor(
    private publicationService: PublicationService,
    private domaineService: DomaineService,
    private authService: AuthService,
    private toast: ToastService,
    private aiService: AiService
  ) {}

  ngOnInit(): void {
    this.loadData();

    // Autocomplete on type
    this.sub.add(this.searchControl.valueChanges.pipe(
      debounceTime(300), distinctUntilChanged()
    ).subscribe(val => {
      if (!val) {
        this.suggestions = [];
        this.applyFilters();
      } else if (val.length >= 2) {
        this.aiService.getAutocompleteSuggestions(val).subscribe({
          next: (res) => this.suggestions = res.suggestions || [],
          error: () => this.suggestions = []
        });
      }
    }));

    this.sub.add(this.typeControl.valueChanges.subscribe(() => this.applyFilters()));
    this.sub.add(this.domaineControl.valueChanges.subscribe(() => this.applyFilters()));
  }

  ngOnDestroy(): void { this.sub.unsubscribe(); }

  get isAdmin(): boolean { return this.authService.isAdmin(); }
  get isModerator(): boolean { return this.authService.isModerator(); }
  get canEdit(): boolean { return this.isAdmin || this.isModerator; } // Ajuster si besoin

  loadData(): void {
    this.isLoading = true;
    this.publicationService.getAll().subscribe(data => {
      this.publications = data;
      this.applyFilters();
      this.isLoading = false;
    });

    this.domaineService.getAll().subscribe(data => {
      this.domaines = data;
    });
  }

  applyFilters(basePublications: Publication[] = this.publications): void {
    let type = this.typeControl.value || '';
    let domaineId = this.domaineControl.value || '';

    this.filteredPublications = basePublications.filter(p => {
      const matchType = type ? p.type === type : true;
      const matchDomaine = domaineId ? p.domaine?.id?.toString() === domaineId : true;
      return matchType && matchDomaine;
    });
  }

  triggerSearch(): void {
    this.showAutocomplete = false;
    const query = this.searchControl.value;
    if (query && query.trim() !== '') {
      this.performSmartSearch(query.trim());
    } else {
      this.applyFilters(this.publications);
    }
  }

  selectSuggestion(suggestion: string): void {
    this.searchControl.setValue(suggestion);
    this.showAutocomplete = false;
    this.triggerSearch();
  }

  hideAutocompleteDelay(): void {
    setTimeout(() => this.showAutocomplete = false, 200);
  }

  performSmartSearch(query: string): void {
    this.isLoading = true;
    this.aiService.searchSemantic(query).subscribe({
      next: (data) => {
        if (!data.results || data.results.length === 0) {
          this.filteredPublications = [];
          this.isLoading = false;
          return;
        }
        
        // Fetch each publication by ID from the backend
        const pubRequests = data.results.map(r => 
          this.publicationService.getById(+r.publicationId).pipe(
            catchError(() => of(null))
          )
        );

        forkJoin(pubRequests).subscribe(pubs => {
          const validPubs = pubs.filter(p => p !== null) as Publication[];
          // Appliquer les filtres de type et domaine sur les résultats IA
          this.applyFilters(validPubs);
          this.isLoading = false;
        });
      },
      error: () => {
        this.isLoading = false;
        this.toast.showError('Erreur lors de la recherche intelligente');
      }
    });
  }

  openDeleteModal(pub: Publication): void {
    this.publicationToDelete = pub;
    this.deleteModalOpen = true;
  }

  closeDeleteModal(): void {
    this.deleteModalOpen = false;
    this.publicationToDelete = null;
  }

  confirmDelete(): void {
    if (!this.publicationToDelete?.id) return;
    this.isDeleting = true;
    const deletedId = this.publicationToDelete.id;
    this.publicationService.delete(deletedId).subscribe({
      next: () => {
        // Keep the AI index consistent (best effort: the next AI-service sync also prunes it)
        this.aiService.removeFromIndex(deletedId).subscribe({ error: () => {} });
        this.publications = this.publications.filter(p => p.id !== this.publicationToDelete!.id);
        this.applyFilters();
        this.toast.showSuccess('Publication supprimée avec succès');
        this.closeDeleteModal();
        this.isDeleting = false;
      },
      error: (err) => {
        this.toast.showError(err.error?.message || 'Erreur lors de la suppression');
        this.closeDeleteModal();
        this.isDeleting = false;
      }
    });
  }

  resetFilters(): void {
    this.searchControl.reset('');
    this.typeControl.reset('');
    this.domaineControl.reset('');
    this.suggestions = [];
    this.applyFilters();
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
}
