export interface LoginRequest {
  username: string;
  password: string;
}

export interface AuthResponse {
  token: string;
  username: string;
  role: string;
  nomComplet?: string;
}

export interface RegisterLecteurRequest {
  nom: string;
  email: string;
  motDePasse: string;
  tel?: string;
}

export interface MessageResponse {
  message: string;
}

export interface ProfilResponse {
  id: number;
  nom: string;
  prenom?: string;
  email: string;
  tel?: string;
  role: string;
  token?: string;
}

export interface ProfilUpdateRequest {
  nom: string;
  prenom?: string;
  email: string;
  tel?: string;
  motDePasseActuel?: string;
  nouveauMotDePasse?: string;
}

export interface UtilisateurAdminItem {
  id: number;
  username: string;
  nom: string;
  prenom?: string;
  tel?: string;
  role: 'ADMIN' | 'LECTEUR';
}
