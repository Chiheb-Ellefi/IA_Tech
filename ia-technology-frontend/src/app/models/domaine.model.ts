export interface Domaine {
  id?: number;
  nom: string;
  description?: string;
  dateCreation?: string;
  chercheurs?: any[];
  responsables?: any[];
  responsableIds?: number[];
}
