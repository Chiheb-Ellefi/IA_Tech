import { Component, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { GRADES } from '../../../models/referentiels';
import { matches } from '../../../shared/public.util';
import { ReactiveFormsModule, FormControl } from '@angular/forms';
import { Subject, Subscription } from 'rxjs';
import { debounceTime, distinctUntilChanged } from 'rxjs/operators';
import { ChercheurService } from '../../../services/chercheur.service';
import { DomaineService } from '../../../services/domaine.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { Chercheur } from '../../../models/chercheur.model';
import { Domaine } from '../../../models/domaine.model';

@Component({
  selector: 'app-list-chercheur',
  standalone: true,
  imports: [CommonModule, RouterLink, ReactiveFormsModule],
  templateUrl: './list-chercheur.component.html',
  styleUrls: ['./list-chercheur.component.scss']
})
export class ListChercheurComponent implements OnInit, OnDestroy {
  chercheurs: Chercheur[] = [];
  filteredChercheurs: Chercheur[] = [];
  domaines: Domaine[] = [];
  
  searchControl = new FormControl('');
  domaineFilterControl = new FormControl('');
  gradeControl = new FormControl('');
  statutControl = new FormControl('');
  readonly grades = GRADES;
  
  isLoading = true;
  deleteModalOpen = false;
  chercheurToDelete: Chercheur | null = null;
  isDeleting = false;
  private sub = new Subscription();

  constructor(
    private chercheurService: ChercheurService,
    private domaineService: DomaineService,
    public authService: AuthService,
    private toast: ToastService,
    private route: ActivatedRoute,
    private router: Router
  ) {}

  /** routerLink sur un <div> ne réagit qu'au clic : la touche Entrée est gérée ici. */
  open(id: number | undefined, event: Event): void {
    if (event.target === event.currentTarget) this.router.navigate(['/chercheurs', id]);
  }

  ngOnInit(): void {
    // Lien « chercheurs de cet axe » depuis la page Axes
    this.sub.add(this.route.queryParamMap.subscribe(p => {
      this.domaineFilterControl.setValue(p.get('domaine') ?? '', { emitEvent: false });
      this.applyFilters();
    }));
    this.loadData();
    this.sub.add(this.gradeControl.valueChanges.subscribe(() => this.applyFilters()));
    this.sub.add(this.statutControl.valueChanges.subscribe(() => this.applyFilters()));

    // Barre de recherche avec Debounce (RxJS)
    this.sub.add(
      this.searchControl.valueChanges.pipe(
        debounceTime(300),
        distinctUntilChanged()
      ).subscribe(() => this.applyFilters())
    );

    this.sub.add(
      this.domaineFilterControl.valueChanges.subscribe(() => this.applyFilters())
    );
  }

  ngOnDestroy(): void {
    this.sub.unsubscribe();
  }

  get isAdmin(): boolean { return this.authService.isAdmin(); }
  get isAuthenticated(): boolean { return this.authService.isLoggedIn(); }

  loadData(): void {
    this.isLoading = true;
    this.chercheurService.getAll().subscribe(data => {
      this.chercheurs = data;
      this.applyFilters();
      this.isLoading = false;
    });

    this.domaineService.getAll().subscribe(data => {
      this.domaines = data;
    });
  }

  applyFilters(): void {
    const q = this.searchControl.value || '';
    const axe = this.domaineFilterControl.value;
    const grade = this.gradeControl.value;
    const statut = this.statutControl.value;

    this.filteredChercheurs = this.chercheurs.filter(ch =>
      (!q || matches(q, ch.prenom, ch.nom, ch.specialite)) &&
      (!axe || !!ch.domaines?.some(d => String(d.id) === axe)) &&
      (!grade || ch.grade === grade) &&
      (!statut || ch.statut === statut)
    ).sort((x, y) => x.nom.localeCompare(y.nom));
  }

  openDeleteModal(chercheur: Chercheur): void {
    this.chercheurToDelete = chercheur;
    this.deleteModalOpen = true;
  }

  closeDeleteModal(): void {
    this.deleteModalOpen = false;
    this.chercheurToDelete = null;
  }

  confirmDelete(): void {
    if (!this.chercheurToDelete?.id) return;
    this.isDeleting = true;
    this.chercheurService.delete(this.chercheurToDelete.id).subscribe({
      next: () => {
        this.chercheurs = this.chercheurs.filter(c => c.id !== this.chercheurToDelete!.id);
        this.applyFilters();
        this.toast.showSuccess('Chercheur supprimé avec succès');
        this.closeDeleteModal();
        this.isDeleting = false;
      },
      error: (err) => {
        const msg = err.error?.message || 'Erreur lors de la suppression. Il est peut-être lié à des publications.';
        this.toast.showError(msg);
        this.closeDeleteModal();
        this.isDeleting = false;
      }
    });
  }
}
