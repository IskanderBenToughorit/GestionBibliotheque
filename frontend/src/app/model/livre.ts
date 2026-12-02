export interface LivreItem {
  id: number;
  titre: string;
  auteur: string;
  isbn: string;
  categorie?: string;
  disponibles: number;
  total: number;
  disponible: boolean;
  disponibilite: string;
}

export interface LivreDetail {
  id: number;
  titre: string;
  auteur: string;
  isbn: string;
  resume?: string;
  categorie?: string;
  quantiteDisponible: number;
  quantiteTotal: number;
  disponible: boolean;
  disponibilite: string;
}

export interface LivreRequest {
  titre: string;
  auteur: string;
  isbn: string;
  categorieId: number;
  resume?: string;
  quantiteTotal: number;
}

export interface CategorieItem {
  id: number;
  nom: string;
  description?: string;
}

export interface CategorieRequest {
  nom: string;
  description?: string;
}

export interface LivreFiltres {
  motCle?: string;
  auteur?: string;
  categorie?: string;
  disponible?: boolean;
}

export interface EmpruntItem {
  id: number;
  titreLivre: string;
  nomUtilisateur: string;
  dateEmprunt: string;
  dateRetourPrevue: string;
  dateRetourEffective?: string;
  statut: 'EN_COURS' | 'RETOURNE' | 'EN_RETARD';
  enRetard: boolean;
}
