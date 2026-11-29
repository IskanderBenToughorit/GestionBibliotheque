import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';
import { AuthService } from './auth-service';
// Faux localStorage en memoire, utilise seulement pendant les tests
function installFakeLocalStorage() {
  const store: Record<string, string> = {};
  vi.stubGlobal('localStorage', {
    getItem: (key: string) => (key in store ? store[key] : null),
    setItem: (key: string, value: string) => { store[key] = String(value); },
    removeItem: (key: string) => { delete store[key]; },
    clear: () => { Object.keys(store).forEach(key => delete store[key]); }
  });
}


// Fabrique un faux token : en-tête.payload.signature (le payload est encodé en base64)
function fakeToken(payload: object): string {
  return 'header.' + btoa(JSON.stringify(payload)) + '.signature';
}

describe('AuthService', () => {
  let service: AuthService;
  let http: HttpTestingController;
  let router: Router;

  beforeEach(() => {
    installFakeLocalStorage();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => http.verify());

  it('login enregistre le token dans le localStorage', () => {
    service.login({ username: 'admin', password: 'admin123' }).subscribe();

    const req = http.expectOne('http://localhost:8080/auth/login');
    expect(req.request.method).toBe('POST');
    req.flush({ token: 'abc', username: 'admin', role: 'ADMIN' });

    expect(localStorage.getItem('token')).toBe('abc');
  });

  it('registerLecteur envoie une requete POST', () => {
    service.registerLecteur({ nom: 'Ali', email: 'ali@mail.com', motDePasse: 'secret123' }).subscribe();

    const req = http.expectOne('http://localhost:8080/auth/register/lecteur');
    expect(req.request.method).toBe('POST');
    req.flush({ message: 'Compte lecteur créé avec succès' });
  });

  it('isLoggedIn est faux sans token et vrai avec un token', () => {
    expect(service.isLoggedIn()).toBe(false);
    localStorage.setItem('token', 'abc');
    expect(service.isLoggedIn()).toBe(true);
  });

  it('getRole et getUsername lisent le token', () => {
    localStorage.setItem('token', fakeToken({ sub: 'admin', role: 'ROLE_ADMIN' }));
    expect(service.getRole()).toBe('ROLE_ADMIN');
    expect(service.getUsername()).toBe('admin');
  });

  it('getRole retourne null sans token', () => {
    expect(service.getRole()).toBeNull();
    expect(service.getUsername()).toBeNull();
  });

  it('logout supprime le token et redirige vers /login', () => {
    const navigate = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    localStorage.setItem('token', 'abc');

    service.logout();

    expect(localStorage.getItem('token')).toBeNull();
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });
});