export interface Auteur { nom: string; chercheur_id: number | null; role: 'auteur' | 'directeur' | 'encadrant'; }
export interface Segment { t: string; m: boolean; }

export interface DocumentRow {
  id: number; type: string; titre: string; annee: number | null; langue: string | null; venue: string | null;
  classement: string | null; doi: string | null; auteurs: Auteur[]; axes: string[]; visibilite: string;
  telechargeable: boolean; fiche_type: string | null; fiche_id: number | null;
  extrait?: { segments: Segment[]; page: number | null; section: string | null; source: 'texte' | 'resume' };
  pourquoi?: { termes: string[]; dans_titre: boolean; dans_mots_cles: boolean; themes: string[]; scores: Record<string, number> };
  ouvert?: boolean;
}

export interface SearchResponse {
  total: number; page: number; taille: number; duree_ms: number; mode: string; modes_disponibles: string[];
  corrigee: string | null; vouliez_vous_dire: string | null; synonymes: string[]; requete_id?: number;
  facettes: Record<string, { valeur: string; nombre: number }[]>;
  resultats: DocumentRow[];
}

export interface Suggestion { texte: string; type: string; }

export interface DocumentDetail extends DocumentRow {
  resumes: { langue: string; origine: string; texte: string }[];
  mots_cles: string[]; sommaire: { titre: string; page: number }[]; nb_pages: number; bibtex: string;
  annexes?: { id: number; nom_origine: string; taille: number }[];
}

export interface AdminDocument {
  id: number; type: string; titre: string; annee: number | null; statut: string; visibilite: string;
  message: string | null; cree_par: string; cree_le: string;
  auteurs: Auteur[]; langue: string | null; doi: string | null; venue: string | null; classement: string | null;
  resume_fr: string | null; resume_en: string | null; resume_auto: string | null;
  mots_cles: string[]; mots_cles_auto: string[]; axes: { nom: string; score: number; valide: boolean }[];
  confiance: Record<string, string>; ecarts: Record<string, { fiche: any; extrait: any }>;
  embargo_fin: string | null; visibilite_apres: string | null; attestation: boolean | number;
  nb_pages: number | null; ocr: number; apercu_url: string; axes_disponibles: string[];
  versions: { version: number; nom_origine: string; courant: number; antivirus: string; televerse_le: string }[];
  journal: { date: string; action: string; statut: string; message: string | null }[];
  doublons_possibles: { id: number; titre: string }[];
  annexes?: { id: number; nom_origine: string; taille: number; cree_le: string }[];
}

export interface LexiqueTerme { id?: number; terme: string; variantes: string[]; axe: string | null; }

export const TYPES_DOCUMENT: Record<string, string> = {
  ARTICLE: 'Article de journal', CONFERENCE: 'Conférence', CHAPITRE: 'Chapitre', THESE: 'Thèse',
  MEMOIRE: 'Mémoire de mastère', RAPPORT: 'Rapport technique'
};
export const VISIBILITES: Record<string, string> = {
  PUBLIC: 'Public', PUBLIC_RESUME: 'Public – résumé seul', INTERNE: 'Interne', PRIVE: 'Privé / embargo'
};
export const STATUTS: Record<string, string> = {
  TELEVERSE: 'Téléversé', EN_TRAITEMENT: 'En traitement', A_VERIFIER: 'À vérifier', PUBLIE: 'Publié',
  ECHEC: 'Échec de traitement', RETIRE: 'Retiré'
};
