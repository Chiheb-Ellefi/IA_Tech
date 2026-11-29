export interface MembreAdmin {
  type: 'ENSEIGNANT_CHERCHEUR' | 'CADRE_ASSISTANT' | 'DOCTORANT' | 'MASTERIEN';
  id: number;
  nom: string;
  prenom: string;
  cin?: string | null;
  grade?: string | null;
  corps?: string | null;
  statut?: string | null;
  etablissement?: string | null;
  universite?: string | null;
  email?: string | null;
}

export interface ImportResult {
  type: string;
  lignes: number;
  crees: number;
  misAJour: number;
  ignores: number;
  avertissements: string[];
  erreurs: string[];
}
