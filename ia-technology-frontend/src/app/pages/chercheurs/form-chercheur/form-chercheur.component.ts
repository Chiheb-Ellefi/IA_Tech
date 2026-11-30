import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators, FormArray, FormControl } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ChercheurService } from '../../../services/chercheur.service';
import { DomaineService } from '../../../services/domaine.service';
import { EtablissementService } from '../../../services/etablissement.service';
import { ToastService } from '../../../services/toast.service';
import { Domaine } from '../../../models/domaine.model';
import { Etablissement } from '../../../models/etablissement.model';
import { CATEGORIES_MEMBRE, GRADES, corpsOf } from '../../../models/referentiels';

import { RichEditorComponent } from '../../../components/shared/rich-editor/rich-editor.component';

@Component({
  selector: 'app-form-chercheur',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, RichEditorComponent],
  templateUrl: './form-chercheur.component.html',
  styleUrls: ['./form-chercheur.component.scss']
})
export class FormChercheurComponent implements OnInit {
  chercheurForm: FormGroup;
  isEditMode = false;
  chercheurId?: number;

  domainesDisponibles: Domaine[] = [];
  etablissements: Etablissement[] = [];
  selectedFile: File | null = null;
  readonly grades = GRADES;
  readonly categories = CATEGORIES_MEMBRE;

  isLoading = false;
  isSaving = false;
  errorMessage = '';

  constructor(
    private fb: FormBuilder,
    private chercheurService: ChercheurService,
    private domaineService: DomaineService,
    private etablissementService: EtablissementService,
    private route: ActivatedRoute,
    private router: Router,
    private toast: ToastService
  ) {
    this.chercheurForm = this.fb.group({
      nom: ['', Validators.required],
      prenom: ['', Validators.required],
      // Facultatifs : les membres importés du rapport d'activité n'ont ni e-mail ni spécialité
      email: ['', Validators.email],
      telephone: [''],
      specialite: [''],
      biographie: [''],
      photo: [''],
      domainesIds: this.fb.array([]),

      // ─── cahier des charges F3 / F5 ───
      categorie: ['ENSEIGNANT_CHERCHEUR', Validators.required],
      grade: [''],
      statut: ['ACTIF'],
      etablissementId: [null],
      cin: ['', Validators.pattern(/^\s*(\d{8})?\s*$/)],
      bureau: [''],
      dateEntree: [null],
      dateSortie: [null],

      // ─── profil académique en ligne ───
      orcid: [''],
      googleScholarUrl: [''],
      researchGateUrl: [''],
      linkedinUrl: [''],

      // ─── page du directeur ───
      directeur: [false],
      motDirecteur: ['']
    });
  }

  /** Corps A/B recalculé en direct (même règle que le serveur). */
  get corps(): string | null {
    return this.chercheurForm.value.categorie === 'ENSEIGNANT_CHERCHEUR' ? corpsOf(this.chercheurForm.value.grade) : null;
  }

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    this.etablissementService.getAll().subscribe(e => this.etablissements = e);

    this.domaineService.getAll().subscribe(doms => {
      this.domainesDisponibles = doms;
      if (idParam) {
        this.isEditMode = true;
        this.chercheurId = +idParam;
        this.loadChercheur();
      }
    });
  }

  get domainesFormArray() {
    return this.chercheurForm.get('domainesIds') as FormArray;
  }

  onFileSelected(event: any): void {
    const file = event.target.files[0];
    if (file) {
      this.selectedFile = file;
      this.chercheurForm.patchValue({ photo: file.name });
    }
  }

  onCheckboxChange(e: any) {
    const checkArray: FormArray = this.chercheurForm.get('domainesIds') as FormArray;
    if (e.target.checked) {
      checkArray.push(new FormControl(+e.target.value));
    } else {
      let i: number = 0;
      checkArray.controls.forEach((item: any) => {
        if (item.value == e.target.value) {
          checkArray.removeAt(i);
          return;
        }
        i++;
      });
    }
  }

  isDomaineSelected(id: number): boolean {
    return this.domainesFormArray.value.includes(id);
  }

  loadChercheur(): void {
    this.isLoading = true;
    // Lecture ADMIN : inclut le CIN et les ids (la lecture publique ne les renvoie pas)
    this.chercheurService.getAdmin(this.chercheurId!).subscribe({
      next: (ch) => {
        const { domaineIds, ...rest } = ch as any;
        this.chercheurForm.patchValue(rest);
        (domaineIds || []).forEach((id: number) => this.domainesFormArray.push(new FormControl(id)));
        this.isLoading = false;
      },
      error: () => {
        this.errorMessage = 'Impossible de charger le chercheur.';
        this.isLoading = false;
      }
    });
  }

  onSubmit(): void {
    if (this.chercheurForm.invalid) return;

    this.isSaving = true;
    this.errorMessage = '';

    const formValue = this.chercheurForm.value;
    const payload = {
      ...formValue,
      domaineIds: formValue.domainesIds,
      etablissementId: formValue.etablissementId || null,
      dateEntree: formValue.dateEntree || null,
      dateSortie: formValue.dateSortie || null,
      // en modification : "" efface le CIN, sinon on le renvoie tel quel
      cin: this.isEditMode ? (formValue.cin ?? '') : (formValue.cin || null)
    };
    delete payload.domainesIds;

    if (this.selectedFile) {
      this.chercheurService.uploadPhoto(this.selectedFile).subscribe({
        next: (res) => {
          payload.photo = res.fileDownloadUri;
          this.executeSave(payload);
        },
        error: err => {
          this.isSaving = false;
          this.errorMessage = err.error?.message || 'Erreur lors de l\'envoi de la photo.';
        }
      });
    } else {
      this.executeSave(payload);
    }
  }

  private executeSave(payload: any): void {
    const request$ = this.isEditMode
      ? this.chercheurService.update(this.chercheurId!, payload)
      : this.chercheurService.create(payload);

    request$.subscribe({
      next: () => {
        this.toast.showSuccess(this.isEditMode ? 'Chercheur modifié avec succès' : 'Chercheur ajouté avec succès');
        this.router.navigate(['/admin/membres']);
      },
      error: err => {
        this.isSaving = false;
        const msg = err.error?.message || 'Erreur lors de l\'enregistrement.';
        this.errorMessage = msg;
        this.toast.showError(msg);
      }
    });
  }
}
