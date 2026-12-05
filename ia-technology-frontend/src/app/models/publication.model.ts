import { Chercheur } from './chercheur.model';
import { Domaine } from './domaine.model';

export type TypePublication = 'ARTICLE' | 'CONFERENCE' | 'CONFERENCE_NATIONALE' | 'CHAPITRE' | 'OUVRAGE' | 'THESE' | 'RAPPORT';

export interface Publication {
  statut?: 'BROUILLON' | 'SOUMIS' | 'PUBLIE' | null;
  id?: number;
  titre: string;
  resume?: string;
  resumeGenere?: boolean | null;
  datePublication: string;
  type: TypePublication;
  doi?: string;
  fichierUrl?: string;
  motsCles?: string;
  venue?: string;                    // titre du journal ou de la conférence
  annee?: number | null;
  indexation?: string | null;        // WOS | SCOPUS | AUTRES | AUCUNE
  estImpactee?: boolean;
  classement?: string | null;
  citations?: number | null;
  sourceClassement?: string | null;
  editeur?: string | null;
  auteursTexte?: string | null;      // auteurs tels que saisis (internes + externes)
  chercheurs?: Chercheur[];
  domaine?: Domaine;
  domaineId?: number;
  chercheurIds?: number[];
  recommendedIds?: string[];
  extractedKeywords?: string[];
}
