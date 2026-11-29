// Référentiels partagés (cahier des charges F3, F4, F6, §3.8)

export const GRADES: string[] = [
  "Professeur d'Enseignement Supérieur",
  'Maître de Conférences',
  'Maître Technologue',
  'Maître Assistant',
  'Technologue',
  'Assistant Technologue',
  'Assistant Contractuel',
  'Post Doc'
];

/** Corps A ou B déduit du grade (même règle que le backend : GradeCorps.java). */
export function corpsOf(grade?: string | null): 'A' | 'B' | null {
  const g = (grade || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().trim();
  if (!g) return null;
  if (g.startsWith('professeur') || g === 'maitre de conferences' || g === 'maitre technologue') return 'A';
  if (g === 'maitre assistant' || g === 'technologue' || g === 'assistant technologue') return 'B';
  return null;
}

export const CATEGORIES_MEMBRE: { value: string; label: string }[] = [
  { value: 'ENSEIGNANT_CHERCHEUR', label: 'Enseignant-chercheur' },
  { value: 'CADRE_ASSISTANT', label: 'Cadre équivalent assistant' }
];

export const LABEL_TYPE_MEMBRE: Record<string, string> = {
  ENSEIGNANT_CHERCHEUR: 'Enseignant-chercheur',
  CADRE_ASSISTANT: 'Cadre équiv. assistant',
  DOCTORANT: 'Doctorant',
  MASTERIEN: 'Mastérien'
};

export const LABEL_STATUT_ETUDIANT: Record<string, string> = {
  EN_COURS: 'En cours',
  SOUTENU: 'Soutenu',
  DIPLOME: 'Diplômé',
  ABANDON: 'Abandon'
};

export const LABEL_TYPE_EVENEMENT: Record<string, string> = {
  CONFERENCE: 'Conférence',
  JOURNEE_RECHERCHE: 'Journée de recherche',
  SEMINAIRE: 'Séminaire',
  ATELIER: 'Atelier'
};

export const INDEXATIONS = ['WOS', 'SCOPUS', 'AUTRES', 'AUCUNE'];

export const MENTIONS = ['Passable', 'Assez bien', 'Bien', 'Très bien', 'Très honorable', 'Très honorable avec félicitations'];
