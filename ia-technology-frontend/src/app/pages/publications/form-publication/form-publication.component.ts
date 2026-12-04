import { SiteSettingsService } from '../../../services/site-settings.service';
import { AuthService } from '../../../services/auth.service';
import { Component, OnDestroy, OnInit } from '@angular/core';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators, FormArray, FormControl } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { PublicationService } from '../../../services/publication.service';
import { DomaineService } from '../../../services/domaine.service';
import { ChercheurService } from '../../../services/chercheur.service';
import { ToastService } from '../../../services/toast.service';
import { AiService } from '../../../services/ai.service';
import { Domaine } from '../../../models/domaine.model';
import { Chercheur } from '../../../models/chercheur.model';
import { switchMap, catchError } from 'rxjs/operators';
import { of } from 'rxjs';

@Component({
  selector: 'app-form-publication',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './form-publication.component.html',
  styleUrls: ['./form-publication.component.scss']
})
export class FormPublicationComponent implements OnInit, OnDestroy {
  apercu: SafeResourceUrl | null = null;
  private objectUrl = '';
  pubForm: FormGroup;
  isEditMode = false;
  pubId?: number;
  
  domainesDisponibles: Domaine[] = [];
  chercheursDisponibles: Chercheur[] = [];
  selectedFile: File | null = null;
  
  isLoading = false;
  isSaving = false;
  isGeneratingResume = false;
  /** §30.3 : un résumé généré doit être relu avant l'enregistrement. */
  resumeRelu = true;

  /** Mode du résumé génératif : modèle local (Ollama), service en ligne (Groq) ou aucun. */
  llm: { provider: 'ollama' | 'groq' | 'aucun'; modele: string | null } = { provider: 'aucun', modele: null };

  get iaExterne(): boolean { return !!this.settings.current.iaExterneActive; }
  get canGenerate(): boolean {
    if (!this.selectedFile) return false;
    if (this.llm.provider === 'ollama') return true;   // local : rien ne quitte le serveur (§23.3)
    return this.llm.provider === 'groq' && this.iaExterne && this.pubForm.value.statut === 'PUBLIE';
  }
  errorMessage = '';

  constructor(
    private fb: FormBuilder,
    private publicationService: PublicationService,
    private domaineService: DomaineService,
    private chercheurService: ChercheurService,
    private route: ActivatedRoute,
    private router: Router,
    private toast: ToastService,
    private aiService: AiService,
    private sanitizer: DomSanitizer,
    private settings: SiteSettingsService,
    private auth: AuthService
  ) {
    this.pubForm = this.fb.group({
      titre: ['', Validators.required],
      // Facultatifs : les publications importées du rapport d'activité n'ont ni résumé ni axe
      resume: [''],
      resumeGenere: [false],
      datePublication: ['', Validators.required],
      type: ['ARTICLE', Validators.required],
      statut: ['BROUILLON'],
      doi: [''],
      citations: [null, Validators.min(0)],
      fichierUrl: [''],
      motsCles: [''],
      // ─── cahier des charges §3.7 / F7 ───
      venue: [''],
      annee: [null],
      indexation: [''],
      estImpactee: [false],
      classement: [''],
      sourceClassement: [''],
      editeur: [''],
      auteursTexte: [''],
      domaine: this.fb.group({
        id: [null]
      }),
      chercheursIds: this.fb.array([], Validators.required)
    });
  }

  ngOnInit(): void {
    this.aiService.summarizeConfig().subscribe({ next: c => this.llm = c, error: () => {} });
    const idParam = this.route.snapshot.paramMap.get('id');
    
    // Charger dépendances : domaines et chercheurs
    this.domaineService.getAll().subscribe(doms => this.domainesDisponibles = doms);
    this.chercheurService.getAll().subscribe(chers => {
      this.chercheursDisponibles = chers;
      
      if (idParam) {
        this.isEditMode = true;
        this.pubId = +idParam;
        this.loadPublication();
      }
    });
  }

  get chercheursFormArray() {
    return this.pubForm.get('chercheursIds') as FormArray;
  }

  onFileSelected(event: any): void {
    const file = event.target.files[0];
    if (file) {
      this.selectedFile = file;
      this.showPdf(URL.createObjectURL(file));
      this.pubForm.patchValue({
        fichierUrl: file.name
      });
    }
  }

  onChercheurCheck(e: any) {
    const checkArray: FormArray = this.chercheursFormArray;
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

  isChercheurSelected(id: number): boolean {
    return this.chercheursFormArray.value.includes(id);
  }

  loadPublication(): void {
    this.isLoading = true;
    this.publicationService.adminGet(this.pubId!).subscribe({
      next: (pub) => {
        // Formatage de la date pour l'input type="date"
        const dateStr = new Date(pub.datePublication).toISOString().substring(0, 10);
        
        this.pubForm.patchValue({
          titre: pub.titre,
          resume: pub.resume,
          resumeGenere: !!pub.resumeGenere,
          datePublication: dateStr,
          type: pub.type,
          statut: pub.statut || 'PUBLIE',
          doi: pub.doi,
          citations: pub.citations ?? null,
          fichierUrl: pub.fichierUrl,
          motsCles: pub.motsCles,
          venue: pub.venue,
          annee: pub.annee,
          indexation: pub.indexation || '',
          estImpactee: !!pub.estImpactee,
          classement: pub.classement,
          sourceClassement: pub.sourceClassement,
          editeur: pub.editeur,
          auteursTexte: pub.auteursTexte,
          domaine: { id: pub.domaine?.id }
        });
        if (pub.fichierUrl) this.showPdf(pub.fichierUrl);
        
        if (pub.chercheurs) {
          pub.chercheurs.forEach(c => {
            if (c.id) this.chercheursFormArray.push(new FormControl(c.id));
          });
        }
        
        this.isLoading = false;
      },
      error: () => {
        this.errorMessage = 'Impossible de charger la publication.';
        this.isLoading = false;
      }
    });
  }

  generateResume(): void {
    if (!this.selectedFile) return;
    this.isGeneratingResume = true;
    this.aiService.summarizePublicationPdf(this.selectedFile, this.auth.getToken()).subscribe({
      next: (res) => {
        if (res.resume) {
          this.pubForm.patchValue({ resume: res.resume, resumeGenere: true });
          this.resumeRelu = false;
          this.toast.showSuccess('Résumé proposé par l\'IA : relisez-le avant d\'enregistrer.');
        }
        this.isGeneratingResume = false;
      },
      error: (err) => {
        this.toast.showError('Échec de la génération du résumé : ' + (err.error?.detail || 'Erreur inconnue'));
        this.isGeneratingResume = false;
      }
    });
  }

  onSubmit(): void {
    if (this.pubForm.invalid || !this.resumeRelu) return;

    this.isSaving = true;
    this.errorMessage = '';
    
    const formValue = this.pubForm.value;
    const payload = {
      ...formValue,
      domaineId: formValue.domaine?.id,
      chercheurIds: formValue.chercheursIds 
    };
    delete payload.domaine;
    delete payload.chercheursIds;

    if (this.selectedFile) {
      this.publicationService.uploadFile(this.selectedFile).subscribe({
        next: (res) => {
          payload.fichierUrl = res.fileDownloadUri;
          this.checkKeywordsAndSave(payload);
        },
        error: err => {
          this.isSaving = false;
          this.errorMessage = err.error?.message || 'Erreur lors de upload du fichier PDF.';
        }
      });
    } else {
      this.checkKeywordsAndSave(payload);
    }
  }

  private checkKeywordsAndSave(payload: any): void {
    if (!payload.motsCles || payload.motsCles.trim() === '') {
      this.aiService.extractKeywords(payload.titre, payload.resume).pipe(
        catchError(() => of({ keywords: [] }))
      ).subscribe(res => {
        if (res.keywords && res.keywords.length > 0) {
          payload.motsCles = res.keywords.join(', ');
          this.pubForm.patchValue({ motsCles: payload.motsCles });
        }
        this.executeSave(payload);
      });
    } else {
      this.executeSave(payload);
    }
  }

  private executeSave(payload: any): void {
    const request$ = this.isEditMode
      ? this.publicationService.update(this.pubId!, payload)
      : this.publicationService.create(payload);

    request$.subscribe({
      next: (res: any) => {
        this.isSaving = false;
        this.toast.showSuccess(
          this.isEditMode ? 'Publication modifiée avec succès' : 'Publication enregistrée. Veuillez vérifier les mots-clés générés par l\'IA.'
        );
        
        if (res.motsCles) {
          this.pubForm.patchValue({ motsCles: res.motsCles });
        }

        if (!this.isEditMode && res.id) {
          this.isEditMode = true;
          this.pubId = res.id;
          
          this.syncAiIndex(res);
          
          this.router.navigate(['/admin/publications/editer', res.id], { replaceUrl: true });
        } else if (this.isEditMode && res.id) {
          this.syncAiIndex(res);
        }
      },
      error: err => {
        this.isSaving = false;
        const msg = err.error?.message || 'Erreur lors de l\'enregistrement.';
        this.errorMessage = msg;
        this.toast.showError(msg);
      }
    });
  }

  /** Seules les publications publiées sont dans l'index de la recherche IA. */
  private syncAiIndex(pub: any): void {
    const request$ = !pub.statut || pub.statut === 'PUBLIE'
      ? this.aiService.indexPublication(pub.id, pub.titre, pub.resume || '', pub.motsCles ? pub.motsCles.split(', ') : [])
      : this.aiService.removeFromIndex(pub.id);
    request$.subscribe({ error: () => {} });
  }

  /** Seules les adresses blob: (fichier choisi) et http(s) sont affichées : jamais javascript: ou data:. */
  private showPdf(url: string): void {
    if (this.objectUrl) URL.revokeObjectURL(this.objectUrl);
    this.objectUrl = url.startsWith('blob:') ? url : '';
    this.apercu = /^(blob:|https?:\/\/)/i.test(url) ? this.sanitizer.bypassSecurityTrustResourceUrl(url) : null;
  }

  ngOnDestroy(): void {
    if (this.objectUrl) URL.revokeObjectURL(this.objectUrl);
  }
}
