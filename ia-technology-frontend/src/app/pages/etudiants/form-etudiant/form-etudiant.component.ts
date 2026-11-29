import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { EtudiantService } from '../../../services/etudiant.service';
import { EtablissementService } from '../../../services/etablissement.service';
import { ChercheurService } from '../../../services/chercheur.service';
import { DomaineService } from '../../../services/domaine.service';
import { ToastService } from '../../../services/toast.service';
import { Etablissement } from '../../../models/etablissement.model';
import { Chercheur } from '../../../models/chercheur.model';
import { Domaine } from '../../../models/domaine.model';
import { EtudiantForm, KindEtudiant } from '../../../models/etudiant.model';
import { LABEL_STATUT_ETUDIANT, MENTIONS } from '../../../models/referentiels';

/** Formulaire F4 (doctorant) / F6 (étudiant en mastère) : data.kind de la route choisit le type. */
@Component({
  selector: 'app-form-etudiant',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './form-etudiant.component.html',
  styleUrls: ['./form-etudiant.component.scss']
})
export class FormEtudiantComponent implements OnInit {
  kind: KindEtudiant = 'doctorants';
  form: FormGroup;
  isEditMode = false;
  id?: number;
  isLoading = false;
  isSaving = false;
  errorMessage = '';
  photoFile: File | null = null;

  etablissements: Etablissement[] = [];
  chercheurs: Chercheur[] = [];
  axes: Domaine[] = [];
  readonly statutLabels = LABEL_STATUT_ETUDIANT;
  readonly mentions = MENTIONS;
  readonly anneeMax = new Date().getFullYear();

  constructor(
    private fb: FormBuilder,
    private route: ActivatedRoute,
    private router: Router,
    private service: EtudiantService,
    private etabService: EtablissementService,
    private chercheurService: ChercheurService,
    private domaineService: DomaineService,
    private toast: ToastService
  ) {
    this.form = this.fb.group({
      nom: ['', Validators.required],
      prenom: ['', Validators.required],
      email: ['', Validators.email],
      cin: ['', Validators.pattern(/^\s*(\d{8})?\s*$/)],
      etablissementId: [null],
      anneePremiereInscription: [null, [Validators.min(1990), Validators.max(this.anneeMax)]],
      promotion: [''],
      statut: ['EN_COURS', Validators.required],
      dateSoutenance: [null],
      mention: [''],
      axeId: [null],
      sujet: [''],
      encadrantIds: [[]],
      photo: ['']
    });
  }

  get isDoctorant(): boolean { return this.kind === 'doctorants'; }
  get titreType(): string { return this.isDoctorant ? 'doctorant' : 'étudiant en mastère'; }
  get statutsDisponibles(): string[] { return this.isDoctorant ? ['EN_COURS', 'SOUTENU', 'ABANDON'] : ['EN_COURS', 'DIPLOME']; }
  get termine(): boolean { return ['SOUTENU', 'DIPLOME'].includes(this.form.value.statut); }
  get listeLien(): string { return `/${this.kind}`; }

  ngOnInit(): void {
    this.kind = this.route.snapshot.data['kind'] as KindEtudiant;
    const idParam = this.route.snapshot.paramMap.get('id');
    this.etabService.getAll().subscribe(e => this.etablissements = e);
    this.chercheurService.getAll().subscribe(c => this.chercheurs = [...c].sort((a, b) => a.nom.localeCompare(b.nom)));
    this.domaineService.getAll().subscribe(d => this.axes = d);

    if (idParam) {
      this.isEditMode = true;
      this.id = +idParam;
      this.isLoading = true;
      this.service.getAdmin(this.kind, this.id).subscribe({
        next: e => { this.form.patchValue({ ...e, encadrantIds: e.encadrantIds || [] }); this.isLoading = false; },
        error: () => { this.errorMessage = 'Impossible de charger la fiche.'; this.isLoading = false; }
      });
    }
  }

  onFile(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.photoFile = input.files && input.files.length ? input.files[0] : null;
  }

  onSubmit(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    if (this.termine && !this.form.value.dateSoutenance) {
      this.errorMessage = 'La date de soutenance est obligatoire pour un statut « soutenu / diplômé ».';
      return;
    }
    this.isSaving = true;
    this.errorMessage = '';
    const v = this.form.value;
    const payload: EtudiantForm = {
      ...v,
      cin: this.isEditMode ? (v.cin ?? '') : (v.cin || null),   // en modification : "" efface, sinon on garde / remplace
      etablissementId: v.etablissementId || null,
      axeId: v.axeId || null,
      dateSoutenance: this.termine ? v.dateSoutenance : null,
      mention: this.termine ? v.mention : null,
      encadrantIds: v.encadrantIds || []
    };
    if (this.photoFile) {
      this.service.uploadPhoto(this.photoFile).subscribe({
        next: r => { payload.photo = r.fileDownloadUri; this.save(payload); },
        error: err => { this.isSaving = false; this.errorMessage = err.error?.message || 'Échec de l\'envoi de la photo.'; }
      });
    } else {
      this.save(payload);
    }
  }

  private save(payload: EtudiantForm): void {
    const req = this.isEditMode ? this.service.update(this.kind, this.id!, payload) : this.service.create(this.kind, payload);
    req.subscribe({
      next: () => { this.toast.showSuccess('Fiche enregistrée'); this.router.navigate([this.listeLien]); },
      error: err => { this.isSaving = false; this.errorMessage = err.error?.message || 'Erreur lors de l\'enregistrement.'; }
    });
  }
}
