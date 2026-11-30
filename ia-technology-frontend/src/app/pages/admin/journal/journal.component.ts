import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../environments/environment';

interface Entree { id: number; action: string; entityName: string; username: string; timestamp: string; details?: string; }

/** Journal d'audit : ajouts, modifications, suppressions, changements de statut et de compte. */
@Component({
  selector: 'app-journal',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="admin-page">
      <div class="page-header"><div>
        <h1 class="page-title">Journal d'audit</h1>
        <p class="page-subtitle">Actions enregistrées, de la plus récente à la plus ancienne.</p>
      </div></div>
      <p role="alert" *ngIf="error">Impossible de charger le journal.</p>
      <div class="card-page table-card" *ngIf="!error">
        <div class="table-responsive">
          <table class="table-modern w-100">
            <thead><tr><th>Date</th><th>Action</th><th>Élément</th><th>Détail</th><th>Utilisateur</th></tr></thead>
            <tbody>
              <tr *ngFor="let e of entrees">
                <td>{{ e.timestamp | date:'dd/MM/yyyy HH:mm:ss' }}</td>
                <td><strong>{{ e.action }}</strong></td>
                <td>{{ e.entityName }}</td>
                <td>{{ e.details || '' }}</td>
                <td>{{ e.username }}</td>
              </tr>
              <tr *ngIf="!entrees.length"><td colspan="5">Aucune action enregistrée.</td></tr>
            </tbody>
          </table>
        </div>
      </div>
      <nav class="pager" *ngIf="pages > 1" aria-label="Pagination">
        <button type="button" class="btn-secondary-modern" (click)="load(page - 1)" [disabled]="page === 0">← Plus récentes</button>
        <span>Page {{ page + 1 }} / {{ pages }}</span>
        <button type="button" class="btn-secondary-modern" (click)="load(page + 1)" [disabled]="page + 1 >= pages">Plus anciennes →</button>
      </nav>
    </div>`,
  styles: [`.pager { display: flex; gap: 12px; align-items: center; justify-content: center; margin-top: 16px; }`]
})
export class JournalComponent implements OnInit {
  readonly taille = 50;
  entrees: Entree[] = [];
  total = 0;
  page = 0;
  error = false;

  constructor(private http: HttpClient) {}

  ngOnInit(): void { this.load(0); }

  get pages(): number { return Math.ceil(this.total / this.taille); }

  load(page: number): void {
    this.http.get<{ contenu: Entree[]; total: number }>(`${environment.apiUrl}/admin/audit`,
      { params: { page, taille: this.taille } }).subscribe({
      next: r => { this.entrees = r.contenu; this.total = r.total; this.page = page; this.error = false; },
      error: () => this.error = true
    });
  }
}
