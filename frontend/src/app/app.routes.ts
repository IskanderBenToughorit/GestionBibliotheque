import { Routes } from '@angular/router';
import { Login } from './login/login';
import { Inscription } from './inscription/inscription';
import { Home } from './home/home';
import { AuthGuard } from './service/auth-guard';

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: 'inscription', component: Inscription },
  { path: 'home', component: Home, canActivate: [AuthGuard] },
  { path: '', redirectTo: 'login', pathMatch: 'full' }
];