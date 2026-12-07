
import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';
import { Layout } from './shared/layout/layout';

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () =>
      import('./features/login/login').then(m => m.Login)
  },
  {
    path: '',
    component: Layout,
    children: [
      // Page d'accueil publique
      {
        path: '',
        loadComponent: () =>
          import('./features/map/map').then(m => m.Map)
      },

      // Carte protégée
      {
        path: 'carte',
        loadComponent: () =>
          import('./features/map/map').then(m => m.Map),
        canActivate: [authGuard]
      },

      // Administration
      {
        path: 'admin',
        loadComponent: () =>
          import('./features/admin/admin').then(m => m.Admin),
        canActivate: [authGuard]
      },

      // Déclarations
      {
        path: 'declarations',
        loadComponent: () =>
          import('./features/declarations/declarations')
            .then(m => m.Declarations),
        canActivate: [authGuard]
      },

      // Gestion des ressources
      {
        path: 'ressources',
        loadComponent: () =>
          import('./features/ressources/ressources')
            .then(m => m.Ressources),
        canActivate: [authGuard]
      },

      // Indicateurs KPI
      {
        path: 'kpis',
        loadComponent: () =>
          import('./features/kpis/kpis').then(m => m.Kpis),
        canActivate: [authGuard]
      },

      // Gestion des vergers
      {
        path: 'vergers',
        loadComponent: () =>
          import('./features/vergers/vergers')
            .then(m => m.Vergers),
        canActivate: [authGuard]
      },

      // Gestion des tournées
      {
        path: 'tournees',
        loadComponent: () =>
          import('./features/tournees/tournees')
            .then(m => m.Tournees),
        canActivate: [authGuard]
      },

      // Notifications
      {
        path: 'notifications',
        loadComponent: () =>
          import('./features/notifications/notifications')
            .then(m => m.Notifications),
        canActivate: [authGuard]
      }
    ]
  },

  // Redirection des routes inconnues
  {
    path: '**',
    redirectTo: ''
  }
];
