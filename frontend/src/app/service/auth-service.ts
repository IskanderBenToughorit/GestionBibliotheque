import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import {
  AuthResponse,
  LoginRequest,
  MessageResponse,
  ProfilResponse,
  ProfilUpdateRequest,
  RegisterLecteurRequest,
  UtilisateurAdminItem
} from '../model/auth';

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private baseUrl = 'http://localhost:8080/auth';
  private profilUrl = 'http://localhost:8080/profil';
  private utilisateursUrl = 'http://localhost:8080/utilisateurs';
  private cachedRole: string | null = null;
  private cachedUsername: string | null = null;

  constructor(private http: HttpClient, private router: Router) {
    this.extractPayload();
  }

  login(credentials: LoginRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(this.baseUrl + '/login', credentials)
      .pipe(
        tap(response => {
          localStorage.setItem('token', response.token);
          if (response.nomComplet) {
            localStorage.setItem('nomComplet', response.nomComplet);
          } else {
            localStorage.removeItem('nomComplet');
          }
          this.extractPayload();
        })
      );
  }

  registerLecteur(request: RegisterLecteurRequest): Observable<MessageResponse> {
    return this.http.post<MessageResponse>(this.baseUrl + '/register/lecteur', request);
  }

  getProfil(): Observable<ProfilResponse> {
    return this.http.get<ProfilResponse>(this.profilUrl);
  }

  updateProfil(request: ProfilUpdateRequest): Observable<ProfilResponse> {
    return this.http.put<ProfilResponse>(this.profilUrl, request).pipe(
      tap(response => {
        if (response.token) {
          localStorage.setItem('token', response.token);
          this.extractPayload();
        }
        const nomComplet = response.prenom
          ? `${response.prenom} ${response.nom}`
          : response.nom;
        if (nomComplet) {
          localStorage.setItem('nomComplet', nomComplet);
        }
      })
    );
  }

  getUtilisateurs(): Observable<UtilisateurAdminItem[]> {
    return this.http.get<UtilisateurAdminItem[]>(this.utilisateursUrl);
  }

  getAdmins(): Observable<UtilisateurAdminItem[]> {
    return this.http.get<UtilisateurAdminItem[]>(`${this.utilisateursUrl}/admins`);
  }

  changerRole(id: number, role: 'ADMIN' | 'LECTEUR'): Observable<UtilisateurAdminItem> {
    return this.http.patch<UtilisateurAdminItem>(`${this.utilisateursUrl}/${id}/role`, { role });
  }

  getToken(): string | null {
    return localStorage.getItem('token');
  }

  logout() {
    localStorage.removeItem('token');
    localStorage.removeItem('nomComplet');
    this.cachedRole = null;
    this.cachedUsername = null;
    this.router.navigate(['/login']);
  }

  getNomComplet(): string | null {
    return localStorage.getItem('nomComplet') || this.getUsername();
  }

  isLoggedIn(): boolean {
    return this.getToken() != null;
  }

  getRole(): string | null {
    if (!this.cachedRole && this.isLoggedIn()) {
      this.extractPayload();
    }
    return this.cachedRole;
  }

  getUsername(): string | null {
    if (!this.cachedUsername && this.isLoggedIn()) {
      this.extractPayload();
    }
    return this.cachedUsername;
  }

  private extractPayload(): void {
    const token = this.getToken();
    if (!token) {
      this.cachedRole = null;
      this.cachedUsername = null;
      return;
    }
    try {
      const payload = JSON.parse(atob(token.split('.')[1]));
      this.cachedRole = payload.role || null;
      this.cachedUsername = payload.sub || null;
    } catch {
      this.cachedRole = null;
      this.cachedUsername = null;
    }
  }
}
