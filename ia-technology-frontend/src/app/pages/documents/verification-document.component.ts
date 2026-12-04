import { Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { Observable } from 'rxjs';
import { switchMap } from 'rxjs/operators';
import { DocumentSearchService } from '../../services/document-search.service';
import { ToastService } from '../../services/toast.service';
import { AdminDocument, Auteur, STATUTS, TYPES_DOCUMENT, VISIBILITES } from '../../models/document.model';

/** Écran de vérification avant publication : PDF à gauche, données modifiables à droite. */
@Component({
  selector: 'app-verification-document',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './verification-document.component.html',
  styleUrls: ['./documents.scss']
})
export class VerificationDocumentComponent implements OnInit, OnDestroy {
  readonly statuts = STATUTS;
  readonly types = TYPES_DOCUMENT;
  readonly visibilites = VISIBILITES;
  id = 0;
  doc: AdminDocument | null = null;
  apercu: SafeResourceUrl | null = null;
  motsCles = '';
  private timer?: ReturnType<typeof setInterval>;

  constructor(private service: DocumentSearchService, private toast: ToastService,
              private route: ActivatedRoute, private sanitizer: DomSanitizer) {}

  ngOnInit(): void {
    this.id = Number(this.route.snapshot.paramMap.get('id'));
    this.load();
    this.timer = setInterval(() => {
      if (this.doc && (this.doc.statut === 'TELEVERSE' || this.doc.statut === 'EN_TRAITEMENT')) this.load();
    }, 3000);
  }

  ngOnDestroy(): void { clearInterval(this.timer); }

  load(): void {
    this.service.adminGet(this.id).subscribe(d => {
      // Axes proposés par le système + autres axes officiels, à cocher
      const present = new Set(d.axes.map(a => a.nom));
      d.axes = [...d.axes, ...d.axes_disponibles.filter(n => !present.has(n)).map(nom => ({ nom, score: 0, valide: false }))];
      d.attestation = !!d.attestation;
      this.doc = d;
      this.motsCles = d.mots_cles.join(', ');
      // URL signée produite par notre propre service
      this.apercu = this.sanitizer.bypassSecurityTrustResourceUrl(this.service.absolute(d.apercu_url));
    });
  }

  addAuthor(): void { this.doc!.auteurs.push({ nom: '', chercheur_id: null, role: 'auteur' } as Auteur); }

  addKeyword(keyword: string): void {
    const list = this.keywords();
    if (!list.includes(keyword)) this.motsCles = [...list, keyword].join(', ');
  }

  private keywords(): string[] { return this.motsCles.split(',').map(k => k.trim()).filter(Boolean); }

  private body(): Partial<AdminDocument> {
    const d = this.doc!;
    return {
      titre: d.titre, type: d.type, annee: d.annee || null, langue: d.langue, doi: d.doi || null, venue: d.venue || null,
      classement: d.classement || null, resume_fr: d.resume_fr || null, resume_en: d.resume_en || null,
      auteurs: d.auteurs.filter(a => a.nom.trim()), mots_cles: this.keywords(), axes: d.axes,
      visibilite: d.visibilite, embargo_fin: d.embargo_fin || null, visibilite_apres: d.visibilite_apres || null,
      attestation: !!d.attestation
    };
  }

  private run(action: Observable<unknown>, message: string): void {
    action.subscribe(() => { this.toast.showSuccess(message); this.load(); });
  }

  save(): void { this.run(this.service.patch(this.id, this.body()), 'Brouillon enregistré'); }
  publish(): void { this.run(this.service.patch(this.id, this.body()).pipe(switchMap(() => this.service.publish(this.id))), 'Document publié'); }
  reprocess(): void { this.run(this.service.reprocess(this.id), 'Traitement relancé'); }
  withdraw(): void { this.run(this.service.withdraw(this.id), 'Document retiré des résultats'); }

  newVersion(files: FileList | null): void {
    if (files?.length) this.run(this.service.newVersion(this.id, files[0]), 'Nouvelle version déposée');
  }

  addAnnexe(files: FileList | null): void {
    if (files?.length) this.run(this.service.addAnnexe(this.id, files[0]), 'Fichier annexe ajouté');
  }

  removeAnnexe(annexeId: number): void {
    this.run(this.service.deleteAnnexe(this.id, annexeId), 'Annexe supprimée');
  }
}
