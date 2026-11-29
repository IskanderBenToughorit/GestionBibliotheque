import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { AuthGuard } from './auth-guard';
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

describe('AuthGuard', () => {
  let guard: AuthGuard;
  let router: Router;

  beforeEach(() => {
    installFakeLocalStorage();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideRouter([])]
    });
    guard = TestBed.inject(AuthGuard);
    router = TestBed.inject(Router);
  });

  it('autorise la route quand on est connecte', () => {
    localStorage.setItem('token', 'abc');
    expect(guard.canActivate()).toBe(true);
  });

  it('refuse la route et redirige vers /login quand on est deconnecte', () => {
    const navigate = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    expect(guard.canActivate()).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });
});