import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { EvenementService } from '../../../services/evenement.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { PhotoEvenement } from '../../../models/evenement.model';
import { RichEditorComponent } from '../../../components/shared/rich-editor/rich-editor.component';
import { LABEL_TYPE_EVENEMENT } from '../../../models/referentiels';

@Component({
  selector: 'app-form-evenement',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, FormsModule, RouterLink, RichEditorComponent],
  templateUrl: './form-evenement.component.html',
  styleUrls: ['./form-evenement.component.scss']
})
export class FormEvenementComponent implements OnInit {
  form: FormGroup;
  isEditMode = false;
  id?: number;
  isLoading = false;
  isSaving = false;
  isUploading = false;
  errorMessage = '';
  photos: PhotoEvenement[] = [];
  readonly types = Object.keys(LABEL_TYPE_EVENEMENT);
  readonly labels = LABEL_TYPE_EVENEMENT;

  constructor(
    private fb: FormBuilder,
    private route: ActivatedRoute,
    private router: Router,
    private service: EvenementService,
    private auth: AuthService,
    private toast: ToastService
  ) {
    this.form = this.fb.group({
      titre: ['', Validators.required],
      type: ['JOURNEE_RECHERCHE', Validators.required],
      dateDebut: [null],
      dateFin: [null],
      annee: [null],
      lieu: [''],
      organisateurs: [''],
      organiseParLabo: [true],
      description: [''],
      programme: [''],
      programmeUrl: [''],
      intervenants: ['']
    });
  }

  get retour(): string { return '/evenements'; }

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.isEditMode = true;
      this.id = +idParam;
      this.isLoading = true;
      this.service.getById(this.id).subscribe({
        next: e => { this.form.patchValue(e); this.photos = [...(e.photos || [])]; this.isLoading = false; },
        error: () => { this.errorMessage = 'Impossible de charger l\'événement.'; this.isLoading = false; }
      });
    }
  }

  // ─── Galerie : upload multiple, légende, ordre ─────────────────────────────
  onPhotos(event: Event): void {
    const input = event.target as HTMLInputElement;
    const files = input.files ? Array.from(input.files) : [];
    if (!files.length) return;
    this.isUploading = true;
    let pending = files.length;
    files.forEach(f => this.service.upload(f).subscribe({
      next: r => this.photos.push({ url: r.fileDownloadUri, legende: '' }),
      error: err => this.toast.showError(err.error?.message || `Échec de l'envoi de ${f.name}`),
      complete: () => { if (--pending === 0) { this.isUploading = false; input.value = ''; } }
    }));
  }

  monter(i: number): void { if (i > 0) [this.photos[i - 1], this.photos[i]] = [this.photos[i], this.photos[i - 1]]; }
  descendre(i: number): void { if (i < this.photos.length - 1) [this.photos[i + 1], this.photos[i]] = [this.photos[i], this.photos[i + 1]]; }
  retirer(i: number): void { this.photos.splice(i, 1); }

  dragFrom = -1;
  dragOver = -1;

  deposer(to: number): void {
    const from = this.dragFrom;
    this.dragFrom = this.dragOver = -1;
    if (from < 0 || from === to) return;
    const [photo] = this.photos.splice(from, 1);
    this.photos.splice(to, 0, photo);
  }

  onProgramme(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (!input.files || !input.files.length) return;
    this.service.upload(input.files[0]).subscribe({
      next: r => this.form.patchValue({ programmeUrl: r.fileDownloadUri }),
      error: err => this.toast.showError(err.error?.message || 'Échec de l\'envoi du programme')
    });
  }

  onSubmit(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    const v = this.form.value;
    if (v.dateDebut && v.dateFin && v.dateFin < v.dateDebut) {
      this.errorMessage = 'La date de fin est antérieure à la date de début.';
      return;
    }
    this.isSaving = true;
    this.errorMessage = '';
    const payload = {
      ...v,
      dateDebut: v.dateDebut || null,
      dateFin: v.dateFin || null,
      photos: this.photos.map(p => ({ url: p.url, legende: p.legende || null }))
    };
    const req = this.isEditMode ? this.service.update(this.id!, payload as any) : this.service.create(payload as any);
    req.subscribe({
      next: () => { this.toast.showSuccess('Événement enregistré'); this.router.navigate([this.retour]); },
      error: err => { this.isSaving = false; this.errorMessage = err.error?.message || 'Erreur lors de l\'enregistrement.'; }
    });
  }
}
