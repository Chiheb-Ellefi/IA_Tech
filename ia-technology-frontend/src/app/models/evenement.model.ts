export type TypeEvenement = 'CONFERENCE' | 'JOURNEE_RECHERCHE' | 'SEMINAIRE' | 'ATELIER';
export type StatutEvenement = 'A_VENIR' | 'EN_COURS' | 'TERMINE';

export interface PhotoEvenement {
  id?: number;
  url: string;
  legende?: string | null;
  ordre?: number;
}

export interface Evenement {
  id?: number;
  titre: string;
  type: TypeEvenement;
  dateDebut?: string | null;
  dateFin?: string | null;
  annee?: number | null;
  lieu?: string | null;
  description?: string | null;
  programme?: string | null;
  programmeUrl?: string | null;
  intervenants?: string | null;
  organiseParLabo: boolean;
  organisateurs?: string | null;
  statut?: StatutEvenement;      // calculé par le serveur
  photos: PhotoEvenement[];
}
