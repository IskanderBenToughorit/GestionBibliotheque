import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { RoleGuard } from './role-guard';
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

function fakeToken(payload: object): string {
  return 'header.' + btoa(JSON.stringify(payload)) + '.signature';
}

function routeWithRole(role: string): ActivatedRouteSnapshot {
  return { data: { role } } as unknown as ActivatedRouteSnapshot;
}

describe('RoleGuard', () => {
  let guard: RoleGuard;
  let router: Router;

  beforeEach(() => {
    installFakeLocalStorage();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideRouter([])]
    });
    guard = TestBed.inject(RoleGuard);
    router = TestBed.inject(Router);
  });

  it('autorise la route quand le role correspond', () => {
    localStorage.setItem('token', fakeToken({ sub: 'admin', role: 'ROLE_ADMIN' }));
    expect(guard.canActivate(routeWithRole('ROLE_ADMIN'))).toBe(true);
  });

  it('refuse la route quand le role ne correspond pas', () => {
    const navigate = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    localStorage.setItem('token', fakeToken({ sub: 'lecteur', role: 'ROLE_LECTEUR' }));

    expect(guard.canActivate(routeWithRole('ROLE_ADMIN'))).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });

  it('refuse la route quand on est deconnecte', () => {
    const navigate = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    expect(guard.canActivate(routeWithRole('ROLE_ADMIN'))).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });
});