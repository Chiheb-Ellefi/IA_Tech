import { Chercheur } from './chercheur.model';
import { Domaine } from './domaine.model';
import { Etablissement } from './etablissement.model';

export type KindEtudiant = 'doctorants' | 'masteriens';
export type StatutEtudiant = 'EN_COURS' | 'SOUTENU' | 'DIPLOME' | 'ABANDON';

/** Lecture publique (sans CIN ni e-mail). Doctorant : sujetThese + directeurs ; Mastérien : sujetMemoire + encadrants. */
export interface Etudiant {
  id?: number;
  nom: string;
  prenom: string;
  photo?: string;
  etablissement?: Etablissement | null;
  anneePremiereInscription?: number | null;
  dateSoutenance?: string | null;
  mention?: string;
  statut: StatutEtudiant;
  axe?: Domaine | null;
  sujetThese?: string;
  directeurs?: Chercheur[];
  sujetMemoire?: string;
  promotion?: string;
  encadrants?: Chercheur[];
}

/** Formulaire / lecture ADMIN (inclut le CIN). */
export interface EtudiantForm {
  id?: number;
  nom: string;
  prenom: string;
  email?: string | null;
  photo?: string | null;
  cin?: string | null;
  etablissementId?: number | null;
  anneePremiereInscription?: number | null;
  dateSoutenance?: string | null;
  mention?: string | null;
  statut: StatutEtudiant;
  axeId?: number | null;
  sujet?: string | null;
  promotion?: string | null;
  encadrantIds: number[];
}
