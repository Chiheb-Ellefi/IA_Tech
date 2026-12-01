import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from './services/auth.service';
import { Routes } from '@angular/router';
import { authGuard }      from './guards/auth.guard';
import { adminGuard }     from './guards/admin.guard';
import { moderatorGuard } from './guards/moderator.guard';

export const routes: Routes = [
  { path: '', redirectTo: '/home', pathMatch: 'full' },

  // ─── Public ─────────────────────────────────────────────────────────────
  {
    path: 'home', title: 'Accueil',
    loadComponent: () => import('./pages/home/home.component').then(m => m.HomeComponent)
  },
  {
    path: 'login', title: 'Connexion',
    loadComponent: () => import('./pages/auth/login/login.component').then(m => m.LoginComponent)
  },
  {
    path: 'forgot-password', title: 'Mot de passe oublié',
    loadComponent: () => import('./pages/auth/password/password.component').then(m => m.PasswordComponent)
  },
  {
    path: 'reset-password', title: 'Nouveau mot de passe',
    loadComponent: () => import('./pages/auth/password/password.component').then(m => m.PasswordComponent)
  },
  {
    path: 'espace-chercheur', title: 'Mon espace chercheur',
    canActivate: [() => inject(AuthService).isChercheur() || inject(Router).createUrlTree(['/login'])],
    loadComponent: () => import('./pages/espace-chercheur/espace-chercheur.component').then(m => m.EspaceChercheurComponent)
  },
  {
    path: 'register', title: 'Créer un compte',
    loadComponent: () => import('./pages/auth/register/register.component').then(m => m.RegisterComponent)
  },
  {
    path: 'chercheurs', title: 'Chercheurs',
    loadComponent: () => import('./pages/chercheurs/list-chercheur/list-chercheur.component').then(m => m.ListChercheurComponent)
  },
  {
    path: 'chercheurs/:id', title: 'Chercheur',
    loadComponent: () => import('./pages/chercheurs/detail-chercheur/detail-chercheur.component').then(m => m.DetailChercheurComponent)
  },
  {
    path: 'publications', title: 'Publications',
    loadComponent: () => import('./pages/publications/list-publication/list-publication.component').then(m => m.ListPublicationComponent)
  },
  {
    path: 'publications/:id', title: 'Publication',
    loadComponent: () => import('./pages/publications/detail-publication/detail-publication.component').then(m => m.DetailPublicationComponent)
  },
  {
    path: 'domaines', title: 'Axes de recherche',
    loadComponent: () => import('./pages/domaines/list-domaine/list-domaine.component').then(m => m.ListDomaineComponent)
  },

  {
    path: 'doctorants', title: 'Doctorants', data: { kind: 'doctorants' },
    loadComponent: () => import('./pages/etudiants/list-etudiant/list-etudiant.component').then(m => m.ListEtudiantComponent)
  },
  {
    path: 'masteriens', title: 'Mastères', data: { kind: 'masteriens' },
    loadComponent: () => import('./pages/etudiants/list-etudiant/list-etudiant.component').then(m => m.ListEtudiantComponent)
  },
  {
    path: 'evenements', title: 'Événements',
    loadComponent: () => import('./pages/evenements/list-evenement/list-evenement.component').then(m => m.ListEvenementComponent)
  },
  {
    path: 'evenements/:id', title: 'Événement',
    loadComponent: () => import('./pages/evenements/detail-evenement/detail-evenement.component').then(m => m.DetailEvenementComponent)
  },
  {
    path: 'directeur', title: 'Mot du directeur',
    loadComponent: () => import('./pages/directeur/directeur.component').then(m => m.DirecteurComponent)
  },

  // ─── Moteur de recherche documentaire (Partie 3) ────────────────────────
  {
    path: 'contact', title: 'Contact',
    loadComponent: () => import('./pages/contact/contact.component').then(m => m.ContactComponent)
  },
  {
    path: 'projets', title: 'Projets',
    loadComponent: () => import('./pages/projets/projets.component').then(m => m.ProjetsComponent)
  },
  {
    path: 'recherche', title: 'Recherche dans les documents',
    loadComponent: () => import('./pages/documents/recherche.component').then(m => m.RechercheComponent)
  },
  {
    path: 'documents/:id',
    loadComponent: () => import('./pages/documents/fiche-document.component').then(m => m.FicheDocumentComponent)
  },
  {
    path: 'thematiques', title: 'Thématiques',
    loadComponent: () => import('./pages/documents/thematiques.component').then(m => m.ThematiquesComponent)
  },

  // ─── Connecté ───────────────────────────────────────────────────────────
  {
    path: 'profile',
    canActivate: [authGuard],
    loadComponent: () => import('./pages/profile/profile.component').then(m => m.ProfileComponent)
  },

  // ─── Modérateur ─────────────────────────────────────────────────────────
  {
    path: 'moderateur',
    canActivate: [moderatorGuard],
    children: [
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
      { 
        path: 'dashboard', 
        loadComponent: () => import('./components/moderateur/dashboard/moderateur-dashboard/moderateur-dashboard.component').then(m => m.ModerateurDashboardComponent)
      },
      { 
        path: 'actualites', 
        loadComponent: () => import('./components/moderateur/actualites/gestion-actualites/gestion-actualites.component').then(m => m.GestionActualitesComponent)
      },
      { 
        path: 'actualites/creer', 
        loadComponent: () => import('./components/moderateur/actualites/form/form-actualite/form-actualite.component').then(m => m.FormActualiteComponent)
      },
      { 
        path: 'actualites/modifier/:id', 
        loadComponent: () => import('./components/moderateur/actualites/form/form-actualite/form-actualite.component').then(m => m.FormActualiteComponent)
      },
        {
          path: 'evenements/nouveau',
          loadComponent: () => import('./pages/evenements/form-evenement/form-evenement.component').then(m => m.FormEvenementComponent)
        },
        {
          path: 'evenements/editer/:id',
          loadComponent: () => import('./pages/evenements/form-evenement/form-evenement.component').then(m => m.FormEvenementComponent)
        },

      { 
        path: 'projets', 
        loadComponent: () => import('./components/moderateur/projets/gestion-projets/gestion-projets.component').then(m => m.GestionProjetsComponent)
      },
      { 
        path: 'projets/creer', 
        loadComponent: () => import('./components/moderateur/projets/form/form-projet/form-projet.component').then(m => m.FormProjetComponent)
      },
      { 
        path: 'projets/modifier/:id', 
        loadComponent: () => import('./components/moderateur/projets/form/form-projet/form-projet.component').then(m => m.FormProjetComponent)
      }
    ]
  },

  // ─── Admin (children) ───────────────────────────────────────────────────
  {
    path: 'admin',
    canActivate: [adminGuard],
    children: [
      {
        path: '',
        redirectTo: 'dashboard',
        pathMatch: 'full'
      },
      {
        path: 'dashboard',
        loadComponent: () => import('./pages/admin/admin-dashboard/admin-dashboard.component').then(m => m.AdminDashboardComponent)
      },
      {
        path: 'chercheurs',
        loadComponent: () => import('./pages/chercheurs/list-chercheur/list-chercheur.component').then(m => m.ListChercheurComponent)
      },
      {
        path: 'chercheurs/nouveau',
        loadComponent: () => import('./pages/chercheurs/form-chercheur/form-chercheur.component').then(m => m.FormChercheurComponent)
      },
      {
        path: 'chercheurs/editer/:id',
        loadComponent: () => import('./pages/chercheurs/form-chercheur/form-chercheur.component').then(m => m.FormChercheurComponent)
      },
      {
        path: 'publications',
        loadComponent: () => import('./pages/publications/list-publication/list-publication.component').then(m => m.ListPublicationComponent)
      },
      {
        path: 'publications/nouveau',
        loadComponent: () => import('./pages/publications/form-publication/form-publication.component').then(m => m.FormPublicationComponent)
      },
      {
        path: 'publications/editer/:id',
        loadComponent: () => import('./pages/publications/form-publication/form-publication.component').then(m => m.FormPublicationComponent)
      },
      {
        path: 'domaines',
        loadComponent: () => import('./pages/domaines/list-domaine/list-domaine.component').then(m => m.ListDomaineComponent)
      },
      {
        path: 'domaines/nouveau',
        loadComponent: () => import('./pages/domaines/form-domaine/form-domaine.component').then(m => m.FormDomaineComponent)
      },
      {
        path: 'domaines/editer/:id',
        loadComponent: () => import('./pages/domaines/form-domaine/form-domaine.component').then(m => m.FormDomaineComponent)
      },
      {
        path: 'doctorants', data: { kind: 'doctorants' },
        loadComponent: () => import('./pages/etudiants/list-etudiant/list-etudiant.component').then(m => m.ListEtudiantComponent)
      },
      {
        path: 'doctorants/nouveau', data: { kind: 'doctorants' },
        loadComponent: () => import('./pages/etudiants/form-etudiant/form-etudiant.component').then(m => m.FormEtudiantComponent)
      },
      {
        path: 'doctorants/editer/:id', data: { kind: 'doctorants' },
        loadComponent: () => import('./pages/etudiants/form-etudiant/form-etudiant.component').then(m => m.FormEtudiantComponent)
      },
      {
        path: 'masteriens', data: { kind: 'masteriens' },
        loadComponent: () => import('./pages/etudiants/list-etudiant/list-etudiant.component').then(m => m.ListEtudiantComponent)
      },
      {
        path: 'masteriens/nouveau', data: { kind: 'masteriens' },
        loadComponent: () => import('./pages/etudiants/form-etudiant/form-etudiant.component').then(m => m.FormEtudiantComponent)
      },
      {
        path: 'masteriens/editer/:id', data: { kind: 'masteriens' },
        loadComponent: () => import('./pages/etudiants/form-etudiant/form-etudiant.component').then(m => m.FormEtudiantComponent)
      },
      {
        path: 'membres',
        loadComponent: () => import('./pages/admin/membres/membres-admin.component').then(m => m.MembresAdminComponent)
      },
      {
        path: 'etablissements',
        loadComponent: () => import('./pages/admin/etablissements/gestion-etablissements.component').then(m => m.GestionEtablissementsComponent)
      },
      {
        path: 'import',
        loadComponent: () => import('./pages/admin/import/import-donnees.component').then(m => m.ImportDonneesComponent)
      },
      {
        path: 'rapport',
        loadComponent: () => import('./pages/admin/rapport/dashboard/rapport-dashboard.component').then(m => m.RapportDashboardComponent)
      },
      {
        path: 'rapport/saisie',
        loadComponent: () => import('./pages/admin/rapport/saisie/rapport-saisie.component').then(m => m.RapportSaisieComponent)
      },
      {
        path: 'rapport/controles',
        loadComponent: () => import('./pages/admin/rapport/controles/rapport-controles.component').then(m => m.RapportControlesComponent)
      },
      {
        path: 'rapport/apercu',
        loadComponent: () => import('./pages/admin/rapport/apercu/rapport-apercu.component').then(m => m.RapportApercuComponent)
      },
      {
        path: 'rapport/rapports',
        loadComponent: () => import('./pages/admin/rapport/rapports/rapport-fichiers.component').then(m => m.RapportFichiersComponent)
      },
      {
        path: 'evenements',
        loadComponent: () => import('./pages/evenements/list-evenement/list-evenement.component').then(m => m.ListEvenementComponent)
      },
      {
        path: 'evenements/nouveau',
        loadComponent: () => import('./pages/evenements/form-evenement/form-evenement.component').then(m => m.FormEvenementComponent)
      },
      {
        path: 'evenements/editer/:id',
        loadComponent: () => import('./pages/evenements/form-evenement/form-evenement.component').then(m => m.FormEvenementComponent)
      },

      {
        path: 'documents',
        loadComponent: () => import('./pages/documents/admin-documents.component').then(m => m.AdminDocumentsComponent)
      },
      {
        path: 'documents/:id',
        loadComponent: () => import('./pages/documents/verification-document.component').then(m => m.VerificationDocumentComponent)
      },
      {
        path: 'moteur',
        loadComponent: () => import('./pages/documents/admin-moteur.component').then(m => m.AdminMoteurComponent)
      },
      {
        path: 'parametres', title: 'Paramètres du site',
        canActivate: [() => inject(AuthService).isSuperAdmin() || inject(Router).createUrlTree(['/admin/dashboard'])],
        loadComponent: () => import('./pages/admin/parametres/parametres.component').then(m => m.ParametresComponent)
      },
      {
        path: 'journal',
        loadComponent: () => import('./pages/admin/journal/journal.component').then(m => m.JournalComponent)
      },
      {
        path: 'users',
        canActivate: [() => inject(AuthService).isSuperAdmin() || inject(Router).createUrlTree(['/admin/dashboard'])],
        loadComponent: () => import('./pages/admin/manage-users/manage-users.component').then(m => m.ManageUsersComponent)
      }
    ]
  },

  // ─── Fallback (Erreurs) ─────────────────────────────────────────────────
  {
    path: 'unauthorized',
    loadComponent: () => import('./pages/error/unauthorized/unauthorized.component').then(m => m.UnauthorizedComponent)
  },
  {
    path: 'not-found',
    loadComponent: () => import('./pages/error/not-found/not-found.component').then(m => m.NotFoundComponent)
  },
  { path: '**', redirectTo: '/not-found' }
];
