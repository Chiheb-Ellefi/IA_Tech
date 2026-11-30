export interface User {
  id?: number;
  username: string;
  email: string;
  nom: string;
  prenom: string;
  role?: 'UTILISATEUR' | 'MODERATEUR' | 'ADMIN' | string;
  actif?: boolean;
  avatar?: string;
}
