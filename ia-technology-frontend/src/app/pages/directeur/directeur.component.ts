import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ChercheurService } from '../../services/chercheur.service';
import { AuthService } from '../../services/auth.service';
import { Chercheur } from '../../models/chercheur.model';

/** Page personnelle du directeur du laboratoire (cahier des charges §3.2). */
@Component({
  selector: 'app-directeur',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './directeur.component.html',
  styleUrls: ['./directeur.component.scss']
})
export class DirecteurComponent implements OnInit {
  directeur: Chercheur | null = null;
  isLoading = true;

  constructor(private service: ChercheurService, private auth: AuthService) {}

  get isAdmin(): boolean { return this.auth.isAdmin(); }

  ngOnInit(): void {
    this.service.getDirecteur().subscribe({
      next: d => { this.directeur = d; this.isLoading = false; },
      error: () => { this.isLoading = false; }
    });
  }

  /** 5 publications les plus récentes. */
  get recentes(): any[] {
    return [...(this.directeur?.publications || [])]
      .sort((a, b) => (b.annee || 0) - (a.annee || 0) || String(b.datePublication || '').localeCompare(String(a.datePublication || '')))
      .slice(0, 5);
  }

  get orcidUrl(): string | null {
    const o = this.directeur?.orcid;
    return o ? (o.startsWith('http') ? o : `https://orcid.org/${o}`) : null;
  }
}
