import { Domaine } from './domaine.model';
import { Etablissement } from './etablissement.model';

export interface Chercheur {
  id?: number;
  nom: string;
  prenom: string;
  email?: string;
  telephone?: string;
  specialite?: string;
  photo?: string;
  biographie?: string;
  domaines?: Domaine[];
  publications?: any[];

  // cahier des charges §3.2 / §3.3 / F3 / F5
  grade?: string;
  corps?: 'A' | 'B' | null;          // calculé par le serveur à partir du grade
  categorie?: string;                // ENSEIGNANT_CHERCHEUR | CADRE_ASSISTANT
  statut?: string;                   // ACTIF | RETRAITE
  bureau?: string;
  orcid?: string;
  googleScholarUrl?: string;
  researchGateUrl?: string;
  linkedinUrl?: string;
  dateEntree?: string | null;
  dateSortie?: string | null;
  directeur?: boolean;
  motDirecteur?: string;
  etablissement?: Etablissement | null;
}

/** Représentation ADMIN (formulaire) : inclut le CIN, jamais renvoyé par l'API publique. */
export interface ChercheurAdmin extends Omit<Chercheur, 'domaines' | 'publications' | 'etablissement'> {
  cin?: string | null;
  etablissementId?: number | null;
  domaineIds?: number[];
}
