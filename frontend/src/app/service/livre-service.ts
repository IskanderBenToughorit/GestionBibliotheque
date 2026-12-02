import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { CategorieItem, CategorieRequest, EmpruntItem, LivreDetail, LivreFiltres, LivreItem, LivreRequest } from '../model/livre';

@Injectable({
  providedIn: 'root'
})
export class LivreService {
  private baseUrl = 'http://localhost:8080/livres';
  private categoriesUrl = 'http://localhost:8080/categories';
  private empruntsUrl = 'http://localhost:8080/emprunts';

  constructor(private http: HttpClient) {}

  getLivres(filtres?: LivreFiltres): Observable<LivreItem[]> {
    let params = new HttpParams();

    if (filtres) {
      if (filtres.motCle && filtres.motCle.trim() !== '') {
        params = params.set('motCle', filtres.motCle.trim());
      }
      if (filtres.auteur && filtres.auteur.trim() !== '') {
        params = params.set('auteur', filtres.auteur.trim());
      }
      if (filtres.categorie && filtres.categorie.trim() !== '') {
        params = params.set('categorie', filtres.categorie.trim());
      }
      if (filtres.disponible !== undefined && filtres.disponible !== null) {
        params = params.set('disponible', filtres.disponible.toString());
      }
    }

    return this.http.get<LivreItem[]>(this.baseUrl, { params });
  }

  getLivreDetail(id: number): Observable<LivreDetail> {
    return this.http.get<LivreDetail>(`${this.baseUrl}/${id}`);
  }

  creerLivre(request: LivreRequest): Observable<LivreDetail> {
    return this.http.post<LivreDetail>(this.baseUrl, request);
  }

  modifierLivre(id: number, request: LivreRequest): Observable<LivreDetail> {
    return this.http.put<LivreDetail>(`${this.baseUrl}/${id}`, request);
  }

  supprimerLivre(id: number): Observable<any> {
    return this.http.delete(`${this.baseUrl}/${id}`);
  }

  getCategories(): Observable<CategorieItem[]> {
    return this.http.get<CategorieItem[]>(this.categoriesUrl);
  }

  creerCategorie(request: CategorieRequest): Observable<CategorieItem> {
    return this.http.post<CategorieItem>(this.categoriesUrl, request);
  }

  modifierCategorie(id: number, request: CategorieRequest): Observable<CategorieItem> {
    return this.http.put<CategorieItem>(`${this.categoriesUrl}/${id}`, request);
  }

  supprimerCategorie(id: number): Observable<any> {
    return this.http.delete(`${this.categoriesUrl}/${id}`);
  }

  emprunter(livreId: number): Observable<EmpruntItem> {
    return this.http.post<EmpruntItem>(this.empruntsUrl, { livreId });
  }

  getMesEmprunts(statut?: string): Observable<EmpruntItem[]> {
    let params = new HttpParams();
    if (statut && statut.trim() !== '') {
      params = params.set('statut', statut.trim());
    }
    return this.http.get<EmpruntItem[]>(`${this.empruntsUrl}/mes-emprunts`, { params });
  }

  getTousLesEmprunts(statut?: string, retard?: boolean): Observable<EmpruntItem[]> {
    let params = new HttpParams();
    if (statut && statut.trim() !== '') {
      params = params.set('statut', statut.trim());
    }
    if (retard !== undefined && retard !== null) {
      params = params.set('retard', retard.toString());
    }
    return this.http.get<EmpruntItem[]>(this.empruntsUrl, { params });
  }

  retournerEmprunt(empruntId: number): Observable<EmpruntItem> {
    return this.http.patch<EmpruntItem>(`${this.empruntsUrl}/${empruntId}/retour`, {});
  }
}
