import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { Home } from './home';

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

describe('Home', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    installFakeLocalStorage();
    await TestBed.configureTestingModule({
      imports: [Home],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('should create', () => {
    const fixture: ComponentFixture<Home> = TestBed.createComponent(Home);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('affiche le tableau de bord ADMIN avec les statistiques globales', () => {
    localStorage.setItem('token', fakeToken({ sub: 'admin', role: 'ROLE_ADMIN' }));

    const fixture = TestBed.createComponent(Home);
    const component = fixture.componentInstance;
    fixture.detectChanges();

    http.expectOne('http://localhost:8080/livres').flush([
      { id: 1, titre: 'Clean Code', auteur: 'Martin', isbn: '111', categorie: 'Info', disponibles: 0, total: 2, disponible: false, disponibilite: '0 / 2' },
      { id: 2, titre: '1984', auteur: 'Orwell', isbn: '222', categorie: 'Roman', disponibles: 3, total: 5, disponible: true, disponibilite: '3 / 5' }
    ]);
    http.expectOne('http://localhost:8080/emprunts').flush([
      { id: 10, titreLivre: 'Clean Code', nomUtilisateur: 'Ali', dateEmprunt: '2026-11-01', dateRetourPrevue: '2026-11-15', statut: 'EN_RETARD', enRetard: true },
      { id: 11, titreLivre: '1984', nomUtilisateur: 'Sara', dateEmprunt: '2026-11-20', dateRetourPrevue: '2026-12-04', statut: 'RETOURNE', enRetard: false }
    ]);
    http.expectOne('http://localhost:8080/categories').flush([
      { id: 1, nom: 'Info' },
      { id: 2, nom: 'Roman' }
    ]);

    fixture.detectChanges();

    expect(component.isAdmin).toBe(true);
    expect(component.isLecteur).toBe(false);
    expect(component.totalTitres).toBe(2);
    expect(component.totalCategories).toBe(2);
    expect(component.adminEmpruntsEnRetard.length).toBe(1);
    expect(component.livresRupture.length).toBe(1);

    const html = fixture.nativeElement.textContent as string;
    expect(html).toContain('Espace Administrateur');
    expect(html).toContain('Gestion des Livres');
    expect(html).toContain('Supervision Emprunts');
  });

  it('affiche le tableau de bord LECTEUR avec ses emprunts personnels', () => {
    localStorage.setItem('token', fakeToken({ sub: 'lecteur@email.com', role: 'ROLE_LECTEUR' }));

    const fixture = TestBed.createComponent(Home);
    const component = fixture.componentInstance;
    fixture.detectChanges();

    http.expectOne('http://localhost:8080/livres').flush([
      { id: 1, titre: 'Clean Code', auteur: 'Martin', isbn: '111', categorie: 'Info', disponibles: 2, total: 2, disponible: true, disponibilite: '2 / 2' }
    ]);
    http.expectOne('http://localhost:8080/emprunts/mes-emprunts').flush([
      { id: 5, titreLivre: 'Clean Code', nomUtilisateur: 'Karimi', dateEmprunt: '2026-11-25', dateRetourPrevue: '2026-12-09', statut: 'EN_COURS', enRetard: false },
      { id: 4, titreLivre: '1984', nomUtilisateur: 'Karimi', dateEmprunt: '2026-10-01', dateRetourPrevue: '2026-10-15', dateRetourEffective: '2026-10-10', statut: 'RETOURNE', enRetard: false }
    ]);

    fixture.detectChanges();

    expect(component.isLecteur).toBe(true);
    expect(component.isAdmin).toBe(false);
    expect(component.lecteurEmpruntsActifs.length).toBe(1);
    expect(component.lecteurEmpruntsRetournesCount).toBe(1);

    const html = fixture.nativeElement.textContent as string;
    expect(html).toContain('Espace Lecteur');
    expect(html).toContain('Mes emprunts en cours');
    expect(html).toContain('1 / 3');
  });
});
