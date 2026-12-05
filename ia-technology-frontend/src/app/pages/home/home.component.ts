import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { Observable, forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { environment } from '../../../environments/environment';
import { PublicationService } from '../../services/publication.service';
import { DomaineService } from '../../services/domaine.service';
import { ActualiteService } from '../../services/actualite.service';
import { ProjetMisEnAvantService } from '../../services/projet-mis-en-avant.service';
import { EvenementService } from '../../services/evenement.service';
import { Publication } from '../../models/publication.model';
import { Domaine } from '../../models/domaine.model';
import { Actualite } from '../../models/actualite.model';
import { ProjetMisEnAvant } from '../../models/projet-mis-en-avant.model';
import { Evenement } from '../../models/evenement.model';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [CommonModule, RouterLink, FormsModule],
  templateUrl: './home.component.html',
  styleUrls: ['./home.component.scss']
})
export class HomeComponent implements OnInit {
  q = '';
  chiffres: { valeur: number; libelle: string; lien: string }[] = [];
  axes: Domaine[] = [];
  publications: Publication[] = [];
  projets: ProjetMisEnAvant[] = [];
  evenements: Evenement[] = [];
  actualites: Actualite[] = [];

  constructor(private http: HttpClient, private router: Router, private publicationService: PublicationService,
              private domaineService: DomaineService, private actualiteService: ActualiteService,
              private projetService: ProjetMisEnAvantService, private evenementService: EvenementService) {}

  ngOnInit(): void {
    // Chaque bloc est indépendant : une erreur ne vide pas toute la page.
    const safe = <T>(source: Observable<T>, empty: T) => source.pipe(catchError(() => of(empty)));
    forkJoin({
      stats: safe(this.http.get<Record<string, number>>(`${environment.apiUrl}/public/stats`), {}),
      axes: safe(this.domaineService.getAll(), []),
      publications: safe(this.publicationService.getAll(), []),
      projets: safe(this.projetService.getActifs(), []),
      evenements: safe(this.evenementService.getUpcoming(), []),
      actualites: safe(this.actualiteService.getAllVisible(), [])
    }).subscribe(data => {
      const s: Record<string, number> = data.stats;
      this.chiffres = [
        { valeur: s['chercheurs'], libelle: 'Chercheurs', lien: '/chercheurs' },
        { valeur: s['doctorants'], libelle: 'Doctorants', lien: '/doctorants' },
        { valeur: s['masteriens'], libelle: 'Mastériens', lien: '/masteriens' },
        { valeur: s['publications'], libelle: 'Publications', lien: '/publications' },
        { valeur: s['projets'], libelle: 'Projets', lien: '/projets' }
      ].filter(c => c.valeur !== undefined);
      this.axes = data.axes;
      const annee = (p: Publication) => p.datePublication ? new Date(p.datePublication).getFullYear() : ((p as any).annee ?? 0);
      this.publications = [...data.publications].sort((a, b) => annee(b) - annee(a)).slice(0, 4);
      this.projets = data.projets.slice(0, 3);
      this.evenements = data.evenements.slice(0, 3);
      this.actualites = data.actualites.slice(0, 3);
    });
  }

  chercher(): void {
    this.router.navigate(['/recherche'], { queryParams: this.q.trim() ? { q: this.q.trim() } : {} });
  }
}
