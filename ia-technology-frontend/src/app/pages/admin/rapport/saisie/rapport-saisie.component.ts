import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { RapportService } from '../../../../services/rapport.service';
import { ConventionService } from '../../../../services/convention.service';
import { ProjetRapportService } from '../../../../services/projet-rapport.service';
import { ProprieteIntellectuelleService } from '../../../../services/propriete-intellectuelle.service';
import { SoutenanceService } from '../../../../services/soutenance.service';
import { ChercheurService } from '../../../../services/chercheur.service';
import { EtudiantService } from '../../../../services/etudiant.service';
import { ToastService } from '../../../../services/toast.service';
import {
  Brevet,
  Campagne,
  Convention,
  Habilitation,
  LigneBudget,
  MasterSoutenuItem,
  ObtentionVegetale,
  Projet,
  RUBRIQUES_BUDGET,
  RubriqueBudget,
  StructureIdentite,
  TexteRapport,
  TheseItem
} from '../../../../models/rapport.model';
import { Chercheur } from '../../../../models/chercheur.model';
import { Etudiant } from '../../../../models/etudiant.model';

type SaisieTab = 'identite' | 'resume' | 'theses' | 'masters' | 'conventions' | 'projets' | 'pi' | 'budget';

@Component({
  selector: 'app-rapport-saisie',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './rapport-saisie.component.html',
  styleUrls: ['../../../../shared/admin-ui.scss', './rapport-saisie.component.scss']
})
export class RapportSaisieComponent implements OnInit {
  year = new Date().getFullYear() - 1;
  years = [2026, 2025, 2024, 2023];
  activeTab: SaisieTab = 'identite';

  campagne: Campagne | null = null;
  chercheurs: Chercheur[] = [];
  doctorants: Etudiant[] = [];
  masteriens: Etudiant[] = [];

  // F1 Identité
  identite: StructureIdentite = {};
  savingIdentite = false;

  // F2 Résumé
  texte: TexteRapport = { historique: '', thematiques: '', bilanGlobal: '' };
  savingTexte = false;

  // F13 Thèses
  theses: TheseItem[] = [];
  theseForm: TheseItem = this.emptyThese();
  editingTheseId: number | null = null;

  // F14 Mastères
  masters: MasterSoutenuItem[] = [];
  masterForm: MasterSoutenuItem = this.emptyMaster();
  editingMasterId: number | null = null;

  // F15 Conventions
  conventions: Convention[] = [];
  convForm: Convention = this.emptyConv();
  editingConvId: number | null = null;

  // F16 Projets
  projets: Projet[] = [];
  projetForm: Projet = this.emptyProjet();
  editingProjetId: number | null = null;

  // F17 Brevets / Obtentions / Habilitations
  brevets: Brevet[] = [];
  brevetForm: Brevet = { type: '', annee: this.year, reference: '', description: '' };
  editingBrevetId: number | null = null;

  obtentions: ObtentionVegetale[] = [];
  obtForm: ObtentionVegetale = { titre: '', annee: this.year, reference: '' };
  editingObtId: number | null = null;

  habilitations: Habilitation[] = [];
  habForm: Habilitation = { titre: '', annee: this.year, titulaireNom: '', encadreurNom: '' };
  editingHabId: number | null = null;

  // F18 Budget
  readonly rubriquesBudget = RUBRIQUES_BUDGET;
  budgetMap: Record<RubriqueBudget, LigneBudget> = {} as any;
  savingBudget = false;

  constructor(
    private route: ActivatedRoute,
    private rapportService: RapportService,
    private conventionService: ConventionService,
    private projetService: ProjetRapportService,
    private piService: ProprieteIntellectuelleService,
    private soutenanceService: SoutenanceService,
    private chercheurService: ChercheurService,
    private etudiantService: EtudiantService,
    private toast: ToastService
  ) {}

  ngOnInit(): void {
    this.route.queryParamMap.subscribe(qp => {
      const y = Number(qp.get('year'));
      if (y) this.year = y;
      const tab = qp.get('tab') as SaisieTab | null;
      if (tab) this.activeTab = tab;
      this.loadCampagneData();
    });

    this.loadIdentite();
    this.loadReferentiels();
    this.loadLists();
  }

  onYearChange(): void {
    this.loadCampagneData();
  }

  private loadReferentiels(): void {
    this.chercheurService.getAll().subscribe({ next: d => (this.chercheurs = d), error: () => {} });
    this.etudiantService.list('doctorants').subscribe({ next: d => (this.doctorants = d), error: () => {} });
    this.etudiantService.list('masteriens').subscribe({ next: d => (this.masteriens = d), error: () => {} });
  }

  private loadIdentite(): void {
    this.rapportService.getIdentite().subscribe({
      next: id => (this.identite = id || {}),
      error: () => this.toast.showError('Erreur chargement identité F1')
    });
  }

  private loadCampagneData(): void {
    this.initBudgetEmpty();
    this.rapportService.getCampagneByAnnee(this.year).subscribe({
      next: c => {
        this.campagne = c;
        this.rapportService.getTexte(c.id).subscribe({
          next: t => (this.texte = t || { historique: '', thematiques: '', bilanGlobal: '' }),
          error: () => {}
        });
        this.rapportService.getBudget(c.id).subscribe({
          next: lignes => {
            this.initBudgetEmpty();
            for (const l of lignes) {
              if (l.rubrique && this.budgetMap[l.rubrique]) {
                this.budgetMap[l.rubrique] = { ...l };
              }
            }
          },
          error: () => {}
        });
      },
      error: () => {
        this.campagne = null;
        this.texte = { historique: '', thematiques: '', bilanGlobal: '' };
      }
    });
  }

  private loadLists(): void {
    this.soutenanceService.getTheses().subscribe({ next: d => (this.theses = d), error: () => {} });
    this.soutenanceService.getMasters().subscribe({ next: d => (this.masters = d), error: () => {} });
    this.conventionService.getAll().subscribe({ next: d => (this.conventions = d), error: () => {} });
    this.projetService.getAll().subscribe({ next: d => (this.projets = d), error: () => {} });
    this.piService.getBrevets().subscribe({ next: d => (this.brevets = d), error: () => {} });
    this.piService.getObtentions().subscribe({ next: d => (this.obtentions = d), error: () => {} });
    this.piService.getHabilitations().subscribe({ next: d => (this.habilitations = d), error: () => {} });
  }

  // ─── F1 Identité ───────────────────────────────────────────────────────────

  saveIdentite(): void {
    if (!this.identite.universite?.trim() || !this.identite.etablissement?.trim()
      || !this.identite.denominationLR?.trim() || !this.identite.codeStructure?.trim()
      || !this.identite.email?.trim()) {
      this.toast.showError('Université, établissement, dénomination, code structure et e-mail sont obligatoires.');
      return;
    }
    this.savingIdentite = true;
    this.rapportService.updateIdentite(this.identite).subscribe({
      next: res => {
        this.identite = res;
        this.savingIdentite = false;
        this.toast.showSuccess('Identité F1 enregistrée');
      },
      error: err => {
        this.savingIdentite = false;
        this.toast.showError(err?.error?.message || 'Erreur sauvegarde F1');
      }
    });
  }

  // ─── F2 Résumé ─────────────────────────────────────────────────────────────

  proposeBilan(): void {
    this.rapportService.getBilanProposition(this.year).subscribe({
      next: res => {
        this.texte.bilanGlobal = res.bilanGlobal;
        this.toast.showInfo('Bilan proposé automatiquement');
      },
      error: () => this.toast.showError('Impossible de proposer le bilan')
    });
  }

  saveTexte(): void {
    if (!this.campagne) {
      this.toast.showError(`Créez d'abord la campagne ${this.year} dans le tableau de bord.`);
      return;
    }
    if ((this.texte.historique?.length || 0) > 500 || (this.texte.bilanGlobal?.length || 0) > 500) {
      this.toast.showError('Historique et bilan global ne doivent pas dépasser 500 caractères.');
      return;
    }
    this.savingTexte = true;
    this.rapportService.updateTexte(this.campagne.id, this.texte).subscribe({
      next: res => {
        this.texte = res;
        this.savingTexte = false;
        this.toast.showSuccess('Résumé F2 enregistré');
      },
      error: err => {
        this.savingTexte = false;
        this.toast.showError(err?.error?.message || 'Erreur sauvegarde F2');
      }
    });
  }

  // ─── F13 Thèses ────────────────────────────────────────────────────────────

  saveThese(): void {
    if (!this.theseForm.titre?.trim() || !this.theseForm.anneeSoutenance) {
      this.toast.showError('Titre et année de soutenance requis.');
      return;
    }
    const req = this.editingTheseId
      ? this.soutenanceService.updateThese(this.editingTheseId, this.theseForm)
      : this.soutenanceService.createThese(this.theseForm);
    req.subscribe({
      next: () => {
        this.toast.showSuccess('Thèse enregistrée');
        this.theseForm = this.emptyThese();
        this.editingTheseId = null;
        this.loadLists();
      },
      error: err => this.toast.showError(err?.error?.message || 'Erreur sauvegarde thèse')
    });
  }

  editThese(t: TheseItem): void {
    this.editingTheseId = t.id || null;
    this.theseForm = {
      ...t,
      doctorantId: t.doctorant?.id,
      encadrantIds: t.encadrants?.map(e => e.id) || []
    };
  }

  deleteThese(id: number): void {
    this.soutenanceService.deleteThese(id).subscribe({
      next: () => { this.toast.showSuccess('Thèse supprimée'); this.loadLists(); },
      error: () => this.toast.showError('Suppression impossible')
    });
  }

  // ─── F14 Mastères ──────────────────────────────────────────────────────────

  saveMaster(): void {
    if (!this.masterForm.sujet?.trim() || !this.masterForm.anneeSoutenance) {
      this.toast.showError('Sujet et année de soutenance requis.');
      return;
    }
    const req = this.editingMasterId
      ? this.soutenanceService.updateMaster(this.editingMasterId, this.masterForm)
      : this.soutenanceService.createMaster(this.masterForm);
    req.subscribe({
      next: () => {
        this.toast.showSuccess('Mastère enregistré');
        this.masterForm = this.emptyMaster();
        this.editingMasterId = null;
        this.loadLists();
      },
      error: err => this.toast.showError(err?.error?.message || 'Erreur sauvegarde mastère')
    });
  }

  editMaster(m: MasterSoutenuItem): void {
    this.editingMasterId = m.id || null;
    this.masterForm = {
      ...m,
      etudiantId: m.etudiant?.id,
      encadrantIds: m.encadrants?.map(e => e.id) || []
    };
  }

  deleteMaster(id: number): void {
    this.soutenanceService.deleteMaster(id).subscribe({
      next: () => { this.toast.showSuccess('Mastère supprimé'); this.loadLists(); },
      error: () => this.toast.showError('Suppression impossible')
    });
  }

  // ─── F15 Conventions ───────────────────────────────────────────────────────

  saveConv(): void {
    if (!this.convForm.partenaire?.trim() || !this.convForm.annee) {
      this.toast.showError('Partenaire et année requis.');
      return;
    }
    const req = this.editingConvId
      ? this.conventionService.update(this.editingConvId, this.convForm)
      : this.conventionService.create(this.convForm);
    req.subscribe({
      next: () => {
        this.toast.showSuccess('Convention enregistrée');
        this.convForm = this.emptyConv();
        this.editingConvId = null;
        this.loadLists();
      },
      error: err => this.toast.showError(err?.error?.message || 'Erreur convention')
    });
  }

  editConv(c: Convention): void {
    this.editingConvId = c.id || null;
    this.convForm = { ...c };
  }

  deleteConv(id: number): void {
    this.conventionService.delete(id).subscribe({
      next: () => { this.toast.showSuccess('Convention supprimée'); this.loadLists(); },
      error: () => this.toast.showError('Suppression impossible')
    });
  }

  // ─── F16 Projets ───────────────────────────────────────────────────────────

  saveProjet(): void {
    if (!this.projetForm.intitule?.trim()) {
      this.toast.showError('Intitulé du projet requis.');
      return;
    }
    const req = this.editingProjetId
      ? this.projetService.update(this.editingProjetId, this.projetForm)
      : this.projetService.create(this.projetForm);
    req.subscribe({
      next: () => {
        this.toast.showSuccess('Projet enregistré');
        this.projetForm = this.emptyProjet();
        this.editingProjetId = null;
        this.loadLists();
      },
      error: err => this.toast.showError(err?.error?.message || 'Erreur projet')
    });
  }

  editProjet(p: Projet): void {
    this.editingProjetId = p.id || null;
    this.projetForm = { ...p };
  }

  deleteProjet(id: number): void {
    this.projetService.delete(id).subscribe({
      next: () => { this.toast.showSuccess('Projet supprimé'); this.loadLists(); },
      error: () => this.toast.showError('Suppression impossible')
    });
  }

  // ─── F17 PI (Brevets / Obtentions / Habilitations) ─────────────────────────

  saveBrevet(): void {
    if (!this.brevetForm.type?.trim() || !this.brevetForm.annee) {
      this.toast.showError('Type et année requis.');
      return;
    }
    const req = this.editingBrevetId
      ? this.piService.updateBrevet(this.editingBrevetId, this.brevetForm)
      : this.piService.createBrevet(this.brevetForm);
    req.subscribe({
      next: () => {
        this.toast.showSuccess('Brevet enregistré');
        this.brevetForm = { type: '', annee: this.year, reference: '', description: '' };
        this.editingBrevetId = null;
        this.loadLists();
      },
      error: err => this.toast.showError(err?.error?.message || 'Erreur brevet')
    });
  }

  deleteBrevet(id: number): void {
    this.piService.deleteBrevet(id).subscribe({
      next: () => { this.toast.showSuccess('Brevet supprimé'); this.loadLists(); }
    });
  }

  saveObtention(): void {
    if (!this.obtForm.titre?.trim() || !this.obtForm.annee) {
      this.toast.showError('Titre et année requis.');
      return;
    }
    const req = this.editingObtId
      ? this.piService.updateObtention(this.editingObtId, this.obtForm)
      : this.piService.createObtention(this.obtForm);
    req.subscribe({
      next: () => {
        this.toast.showSuccess('Obtention végétale enregistrée');
        this.obtForm = { titre: '', annee: this.year, reference: '' };
        this.editingObtId = null;
        this.loadLists();
      },
      error: err => this.toast.showError(err?.error?.message || 'Erreur obtention')
    });
  }

  deleteObtention(id: number): void {
    this.piService.deleteObtention(id).subscribe({
      next: () => { this.toast.showSuccess('Obtention supprimée'); this.loadLists(); }
    });
  }

  saveHabilitation(): void {
    if (!this.habForm.titre?.trim() || !this.habForm.annee) {
      this.toast.showError('Titre et année requis.');
      return;
    }
    const req = this.editingHabId
      ? this.piService.updateHabilitation(this.editingHabId, this.habForm)
      : this.piService.createHabilitation(this.habForm);
    req.subscribe({
      next: () => {
        this.toast.showSuccess('Habilitation enregistrée');
        this.habForm = { titre: '', annee: this.year, titulaireNom: '', encadreurNom: '' };
        this.editingHabId = null;
        this.loadLists();
      },
      error: err => this.toast.showError(err?.error?.message || 'Erreur habilitation')
    });
  }

  deleteHabilitation(id: number): void {
    this.piService.deleteHabilitation(id).subscribe({
      next: () => { this.toast.showSuccess('Habilitation supprimée'); this.loadLists(); }
    });
  }

  // ─── F18 Budget (reliquat calculé en direct) ───────────────────────────────

  private initBudgetEmpty(): void {
    const map: any = {};
    for (const r of this.rubriquesBudget) {
      map[r.code] = { rubrique: r.code, creditsDisponibles: 0, creditsEngages: 0 };
    }
    this.budgetMap = map;
  }

  reliquatOf(code: RubriqueBudget): number {
    const l = this.budgetMap[code];
    return (Number(l?.creditsDisponibles) || 0) - (Number(l?.creditsEngages) || 0);
  }

  get totalBudgetDispo(): number {
    return this.rubriquesBudget.reduce((acc, r) => acc + (Number(this.budgetMap[r.code]?.creditsDisponibles) || 0), 0);
  }

  get totalBudgetEngages(): number {
    return this.rubriquesBudget.reduce((acc, r) => acc + (Number(this.budgetMap[r.code]?.creditsEngages) || 0), 0);
  }

  get totalBudgetReliquat(): number {
    return this.totalBudgetDispo - this.totalBudgetEngages;
  }

  saveBudgetLigne(code: RubriqueBudget): void {
    if (!this.campagne) {
      this.toast.showError(`Créez d'abord la campagne ${this.year}.`);
      return;
    }
    const l = this.budgetMap[code];
    this.savingBudget = true;
    this.rapportService.upsertBudgetLigne(this.campagne.id, {
      rubrique: code,
      creditsDisponibles: Number(l.creditsDisponibles) || 0,
      creditsEngages: Number(l.creditsEngages) || 0
    }).subscribe({
      next: saved => {
        this.budgetMap[code] = saved;
        this.savingBudget = false;
        this.toast.showSuccess('Ligne budgétaire enregistrée');
      },
      error: err => {
        this.savingBudget = false;
        this.toast.showError(err?.error?.message || 'Erreur sauvegarde budget');
      }
    });
  }

  // ─── Helpers ───────────────────────────────────────────────────────────────

  private emptyThese(): TheseItem {
    return { titre: '', sujet: '', anneeSoutenance: this.year, encadrantIds: [] };
  }
  private emptyMaster(): MasterSoutenuItem {
    return { sujet: '', anneeSoutenance: this.year, encadrantIds: [] };
  }
  private emptyConv(): Convention {
    return { annee: this.year, type: 'SOCIO_ECONOMIQUE', partenaire: '', reference: '', objet: '' };
  }
  private emptyProjet(): Projet {
    return { intitule: '', coordinateur: '', annee: this.year, partenaire: '' };
  }
}
