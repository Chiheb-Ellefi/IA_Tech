export type StatutCampagne = 'PREPARATION' | 'SAISIE_OUVERTE' | 'REVUE' | 'CLOTUREE';
export type TypeConvention = 'SOCIO_ECONOMIQUE' | 'COOPERATION_INTERNATIONALE';
export type NatureRapport = 'PROVISOIRE' | 'FINALE';
export type FormatRapport = 'DOCX' | 'PDF' | 'XLSX' | 'ZIP';

export type RubriqueBudget =
  | 'EQUIPEMENTS'
  | 'SOUS_TRAITANCE'
  | 'CONSOMMABLES_PETITS_MATERIELS'
  | 'MISSIONS'
  | 'STAGES'
  | 'DEPLACEMENT_HEBERGEMENT'
  | 'MANIFESTATIONS_SCIENTIFIQUES'
  | 'VACATIONS'
  | 'DOCUMENTATION_RESEAUX'
  | 'MAINTENANCE_DIVERS';

export const RUBRIQUES_BUDGET: { code: RubriqueBudget; label: string }[] = [
  { code: 'EQUIPEMENTS', label: 'Équipements' },
  { code: 'SOUS_TRAITANCE', label: 'Sous-traitance' },
  { code: 'CONSOMMABLES_PETITS_MATERIELS', label: 'Consommables et petits matériels' },
  { code: 'MISSIONS', label: 'Missions' },
  { code: 'STAGES', label: 'Stages' },
  { code: 'DEPLACEMENT_HEBERGEMENT', label: 'Déplacement et hébergement' },
  { code: 'MANIFESTATIONS_SCIENTIFIQUES', label: 'Manifestations scientifiques' },
  { code: 'VACATIONS', label: 'Vacations' },
  { code: 'DOCUMENTATION_RESEAUX', label: 'Documentation et réseaux' },
  { code: 'MAINTENANCE_DIVERS', label: 'Maintenance et divers' }
];

export interface StructureIdentite {
  id?: number;
  universite?: string;
  etablissement?: string;
  denominationLR?: string;
  codeStructure?: string;
  chef?: { id: number; nom: string; prenom: string; grade?: string };
  chefNomManuel?: string;
  grade?: string;
  fonctionAdministrative?: string;
  tel?: string;
  fax?: string;
  email?: string;
  siteWeb?: string;
}

export interface Campagne {
  id: number;
  annee: number;
  statut: StatutCampagne;
  dateDebut?: string;
  dateEcheance?: string;
  dateArreteBudget?: string;
  creePar?: string;
  creeLe?: string;
}

export interface TexteRapport {
  id?: number;
  historique?: string;
  thematiques?: string;
  bilanGlobal?: string;
}

export interface LigneBudget {
  id?: number;
  rubrique: RubriqueBudget;
  creditsDisponibles: number;
  creditsEngages: number;
  reliquat?: number;
}

export interface Convention {
  id?: number;
  annee: number;
  reference?: string;
  type: TypeConvention;
  partenaire: string;
  objet?: string;
}

export interface Projet {
  id?: number;
  intitule: string;
  coordinateur?: string;
  annee?: number;
  partenaire?: string;
}

export interface Brevet {
  id?: number;
  type: string;
  annee: number;
  reference?: string;
  description?: string;
}

export interface ObtentionVegetale {
  id?: number;
  titre: string;
  annee: number;
  reference?: string;
}

export interface Habilitation {
  id?: number;
  titre: string;
  annee: number;
  titulaireId?: number;
  titulaireNom?: string;
  titulaire?: { id: number; nom: string; prenom: string };
  encadreurId?: number;
  encadreurNom?: string;
  encadreur?: { id: number; nom: string; prenom: string };
}

export interface TheseItem {
  id?: number;
  titre: string;
  sujet?: string;
  anneeSoutenance: number;
  anneePremiereInscription?: number;
  dateSoutenance?: string;
  mention?: string;
  doctorantId?: number;
  doctorant?: { id: number; nom: string; prenom: string };
  encadrantIds?: number[];
  encadrants?: { id: number; nom: string; prenom: string }[];
}

export interface MasterSoutenuItem {
  id?: number;
  sujet: string;
  anneeSoutenance: number;
  anneePremiereInscription?: number;
  mention?: string;
  etudiantId?: number;
  etudiant?: { id: number; nom: string; prenom: string };
  encadrantIds?: number[];
  encadrants?: { id: number; nom: string; prenom: string }[];
}

export interface RegleRapport {
  cle: string;
  valeur: string;
  valeurDefaut?: string;
  description?: string;
}

export interface LigneRecap {
  libelle: string;
  valeur: string;
}

export interface RubriqueRecap {
  numero: string;
  titre: string;
  lignes: LigneRecap[];
}

export interface ReportSummary {
  annee: number;
  reglesAppliquees: Record<string, string>;
  rubriques: RubriqueRecap[];
  corpsA: number;
  corpsB: number;
  doctorants: number;
  masteriens: number;
  cadres: number;
  publicationsImpactees: number;
  ouvrages: number;
  articlesEtChapitres: number;
  brevets: number;
  obtentionsVegetales: number;
  habilitations: number;
  thesesSoutenues: number;
  mastersSoutenus: number;
  seminaires: number;
  conventionsSocioEco: number;
  cooperationInternationale: number;
  reliquatBudget: number;
}

export interface CheckItem {
  code: string;
  severite: 'BLOQUANT' | 'AVERTISSEMENT';
  rubrique: string;
  message: string;
  entite?: string;
  entiteId?: number;
}

export interface ReportChecks {
  annee: number;
  canGenerateFinal: boolean;
  bloquantCount: number;
  avertissementCount: number;
  bloquants: CheckItem[];
  avertissements: CheckItem[];
}

export interface TableauDetaille {
  numero: string;
  code: string;
  titre: string;
  colonnes: string[];
  lignes: Record<string, any>[];
  total: number;
  totalPhrase: string;
  surligneJaune: boolean;
}

export interface SectionPreview {
  numero: string;
  titre: string;
  type: 'IDENTITE' | 'RESUME' | 'RECAPITULATIF' | 'TABLEAUX_DETAILLES';
  contenu?: any;
  tableaux?: TableauDetaille[];
}

export interface ReportPreview {
  annee: number;
  withCin: boolean;
  enTeteFixe: string[];
  sections: SectionPreview[];
}

export interface RapportVersion {
  id: number;
  annee: number;
  version: number;
  nature: NatureRapport;
  format: FormatRapport;
  nomFichier: string;
  taille: number;
  sha256: string;
  avecCin: boolean;
  generePar: string;
  genereLe: string;
}
