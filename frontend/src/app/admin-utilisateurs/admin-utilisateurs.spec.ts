import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { AdminUtilisateursComponent } from './admin-utilisateurs';
import { ToastService } from '../service/toast-service';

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

describe('AdminUtilisateursComponent', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    installFakeLocalStorage();
    localStorage.setItem('token', fakeToken({ sub: 'admin', role: 'ROLE_ADMIN' }));

    await TestBed.configureTestingModule({
      imports: [AdminUtilisateursComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('charge la liste des utilisateurs', () => {
    const fixture = TestBed.createComponent(AdminUtilisateursComponent);
    const component = fixture.componentInstance;
    fixture.detectChanges();

    http.expectOne('http://localhost:8080/utilisateurs').flush([
      { id: 1, username: 'admin', nom: 'admin', role: 'ADMIN' },
      { id: 2, username: 'lecteur@email.com', nom: 'Karimi', role: 'LECTEUR' },
    ]);

    expect(component.utilisateurs.length).toBe(2);
    expect(component.totalAdmins).toBe(1);
    expect(component.totalLecteurs).toBe(1);
  });

  it('promeut un lecteur en ADMIN', () => {
    const toastSpy = vi.spyOn(TestBed.inject(ToastService), 'show').mockImplementation(() => {});
    const fixture = TestBed.createComponent(AdminUtilisateursComponent);
    const component = fixture.componentInstance;
    fixture.detectChanges();

    const lecteur = { id: 2, username: 'lecteur@email.com', nom: 'Karimi', role: 'LECTEUR' as const };
    http.expectOne('http://localhost:8080/utilisateurs').flush([lecteur]);

    component.ouvrirConfirmation(lecteur, 'ADMIN');
    expect(component.afficherModalConfirmation).toBe(true);

    component.confirmerChangementRole();
    const patchReq = http.expectOne('http://localhost:8080/utilisateurs/2/role');
    expect(patchReq.request.method).toBe('PATCH');
    expect(patchReq.request.body).toEqual({ role: 'ADMIN' });
    patchReq.flush({ id: 2, username: 'lecteur@email.com', nom: 'Karimi', role: 'ADMIN' });

    http.expectOne('http://localhost:8080/utilisateurs').flush([
      { id: 2, username: 'lecteur@email.com', nom: 'Karimi', role: 'ADMIN' },
    ]);

    expect(toastSpy).toHaveBeenCalledWith('lecteur@email.com a été promu Administrateur.', 'success');
  });

  it('rétrograde un autre admin en LECTEUR et empêche de se rétrograder soi-même', () => {
    const toastSpy = vi.spyOn(TestBed.inject(ToastService), 'show').mockImplementation(() => {});
    const fixture = TestBed.createComponent(AdminUtilisateursComponent);
    const component = fixture.componentInstance;
    fixture.detectChanges();

    const moi = { id: 1, username: 'admin', nom: 'admin', role: 'ADMIN' as const };
    const autreAdmin = { id: 3, username: 'admin2@email.com', nom: 'Admin2', role: 'ADMIN' as const };
    http.expectOne('http://localhost:8080/utilisateurs').flush([moi, autreAdmin]);

    // Auto-rétrogradation bloquée
    component.ouvrirConfirmation(moi, 'LECTEUR');
    expect(component.afficherModalConfirmation).toBe(false);
    expect(toastSpy).toHaveBeenCalledWith('Vous ne pouvez pas rétrograder votre propre compte.', 'warning');

    // Rétrogradation d'un autre admin autorisée
    component.ouvrirConfirmation(autreAdmin, 'LECTEUR');
    expect(component.afficherModalConfirmation).toBe(true);
    component.confirmerChangementRole();

    const patchReq = http.expectOne('http://localhost:8080/utilisateurs/3/role');
    expect(patchReq.request.method).toBe('PATCH');
    expect(patchReq.request.body).toEqual({ role: 'LECTEUR' });
    patchReq.flush({ id: 3, username: 'admin2@email.com', nom: 'Admin2', role: 'LECTEUR' });

    http.expectOne('http://localhost:8080/utilisateurs').flush([
      moi,
      { id: 3, username: 'admin2@email.com', nom: 'Admin2', role: 'LECTEUR' },
    ]);

    expect(toastSpy).toHaveBeenCalledWith('admin2@email.com a été rétrogradé Lecteur.', 'success');
  });
});
