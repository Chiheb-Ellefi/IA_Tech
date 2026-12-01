export interface ProjetMisEnAvant {
  id?: number;
  titre: string;
  description?: string;
  lienPublication?: number;
  domaineId?: number | null;
  imageUrl?: string;
  ordre?: number;
  actif?: boolean;
  ajoutePar?: string;
}
