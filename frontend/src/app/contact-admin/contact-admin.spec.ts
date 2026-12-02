import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { ContactAdminComponent } from './contact-admin';

describe('ContactAdminComponent', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ContactAdminComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('charge et affiche les détails des administrateurs', () => {
    const fixture = TestBed.createComponent(ContactAdminComponent);
    const component = fixture.componentInstance;
    fixture.detectChanges();

    http.expectOne('http://localhost:8080/utilisateurs/admins').flush([
      {
        id: 1,
        username: 'admin@bib.com',
        nom: 'Benali',
        prenom: 'Amine',
        tel: '20112233',
        role: 'ADMIN',
      },
    ]);

    fixture.detectChanges();

    expect(component.admins.length).toBe(1);
    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Amine Benali');
    expect(text).toContain('admin@bib.com');
    expect(text).toContain('20112233');
  });
});
