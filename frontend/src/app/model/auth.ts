export interface LoginRequest {
  username: string;
  password: string;
}

export interface AuthResponse {
  token: string;
  username: string;
  role: string;
}

export interface RegisterLecteurRequest {
  nom: string;
  email: string;
  motDePasse: string;
}

export interface MessageResponse {
  message: string;
}