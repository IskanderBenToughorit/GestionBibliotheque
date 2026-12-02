import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { ProfilComponent } from './profil';

describe('ProfilComponent', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ProfilComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('charge et affiche les informations du profil', () => {
    const fixture = TestBed.createComponent(ProfilComponent);
    const component = fixture.componentInstance;
    fixture.detectChanges();

    http.expectOne('http://localhost:8080/profil').flush({
      id: 1,
      nom: 'Karimi',
      prenom: 'Amine',
      email: 'karimi@email.com',
      tel: '22334455',
      role: 'LECTEUR',
    });

    fixture.detectChanges();

    expect(component.profil?.nom).toBe('Karimi');
    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Amine Karimi');
    expect(text).toContain('karimi@email.com');
  });

  it('permet de modifier les informations du profil', () => {
    const fixture = TestBed.createComponent(ProfilComponent);
    const component = fixture.componentInstance;
    fixture.detectChanges();

    http.expectOne('http://localhost:8080/profil').flush({
      id: 1,
      nom: 'Karimi',
      prenom: 'Amine',
      email: 'karimi@email.com',
      tel: '22334455',
      role: 'LECTEUR',
    });

    component.activerEdition();
    component.formModel.nom = 'Karimi-Edit';
    component.enregistrer();

    const req = http.expectOne('http://localhost:8080/profil');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body.nom).toBe('Karimi-Edit');

    req.flush({
      id: 1,
      nom: 'Karimi-Edit',
      email: 'karimi@email.com',
      role: 'LECTEUR',
    });

    expect(component.modeEdition).toBe(false);
    expect(component.profil?.nom).toBe('Karimi-Edit');
  });
});
