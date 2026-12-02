import { Routes } from '@angular/router';
import { Login } from './login/login';
import { Inscription } from './inscription/inscription';
import { Home } from './home/home';
import { CatalogueComponent } from './catalogue/catalogue';
import { LivreDetailComponent } from './livre-detail/livre-detail';
import { MonEspaceComponent } from './mon-espace/mon-espace';
import { AdminEmpruntsComponent } from './admin-emprunts/admin-emprunts';
import { AdminLivresComponent } from './admin-livres/admin-livres';
import { AdminCategoriesComponent } from './admin-categories/admin-categories';
import { AdminUtilisateursComponent } from './admin-utilisateurs/admin-utilisateurs';
import { ContactAdminComponent } from './contact-admin/contact-admin';
import { ProfilComponent } from './profil/profil';
import { AuthGuard } from './service/auth-guard';
import { RoleGuard } from './service/role-guard';

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: 'inscription', component: Inscription },
  { path: 'home', component: Home, canActivate: [AuthGuard] },
  { path: 'catalogue', component: CatalogueComponent, canActivate: [AuthGuard] },
  { path: 'livres/:id', component: LivreDetailComponent, canActivate: [AuthGuard] },
  { path: 'contact-admin', component: ContactAdminComponent, canActivate: [AuthGuard] },
  { path: 'profil', component: ProfilComponent, canActivate: [AuthGuard] },
  {
    path: 'mon-espace',
    component: MonEspaceComponent,
    canActivate: [RoleGuard],
    data: { role: 'ROLE_LECTEUR' }
  },
  {
    path: 'admin/emprunts',
    component: AdminEmpruntsComponent,
    canActivate: [RoleGuard],
    data: { role: 'ROLE_ADMIN' }
  },
  {
    path: 'admin/livres',
    component: AdminLivresComponent,
    canActivate: [RoleGuard],
    data: { role: 'ROLE_ADMIN' }
  },
  {
    path: 'admin/categories',
    component: AdminCategoriesComponent,
    canActivate: [RoleGuard],
    data: { role: 'ROLE_ADMIN' }
  },
  {
    path: 'admin/utilisateurs',
    component: AdminUtilisateursComponent,
    canActivate: [RoleGuard],
    data: { role: 'ROLE_ADMIN' }
  },
  { path: '', redirectTo: 'login', pathMatch: 'full' }
];
