import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AdminCategoriesComponent } from './admin-categories';
import { ToastService } from '../service/toast-service';

describe('AdminCategoriesComponent', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AdminCategoriesComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('charge les catégories et compte les livres associés', () => {
    const fixture = TestBed.createComponent(AdminCategoriesComponent);
    const component = fixture.componentInstance;
    fixture.detectChanges();

    http.expectOne('http://localhost:8080/categories').flush([
      { id: 1, nom: 'Informatique', description: 'Dev' },
      { id: 2, nom: 'Vide', description: 'Sans livre' },
    ]);
    http.expectOne('http://localhost:8080/livres').flush([
      { id: 10, titre: 'Clean Code', auteur: 'Martin', isbn: '123', categorie: 'Informatique', disponibles: 2, total: 2, disponible: true, disponibilite: '2 / 2' },
    ]);

    expect(component.categories.length).toBe(2);
    expect(component.compterLivres('Informatique')).toBe(1);
    expect(component.compterLivres('Vide')).toBe(0);
  });

  it('permet de créer une nouvelle catégorie', () => {
    const toastSpy = vi.spyOn(TestBed.inject(ToastService), 'show').mockImplementation(() => {});
    const fixture = TestBed.createComponent(AdminCategoriesComponent);
    const component = fixture.componentInstance;
    fixture.detectChanges();

    http.expectOne('http://localhost:8080/categories').flush([]);
    http.expectOne('http://localhost:8080/livres').flush([]);

    component.ouvrirModalCreation();
    component.formModel = { nom: 'Histoire', description: 'Ouvrages historiques' };
    component.enregistrerCategorie();

    const postReq = http.expectOne('http://localhost:8080/categories');
    expect(postReq.request.method).toBe('POST');
    expect(postReq.request.body.nom).toBe('Histoire');
    postReq.flush({ id: 3, nom: 'Histoire', description: 'Ouvrages historiques' });

    // Rechargement après création
    http.expectOne('http://localhost:8080/categories').flush([
      { id: 3, nom: 'Histoire', description: 'Ouvrages historiques' },
    ]);
    http.expectOne('http://localhost:8080/livres').flush([]);

    expect(toastSpy).toHaveBeenCalledWith('Catégorie "Histoire" ajoutée avec succès !', 'success');
  });

  it('refuse la suppression si la catégorie possède au moins un livre', () => {
    const toastSpy = vi.spyOn(TestBed.inject(ToastService), 'show').mockImplementation(() => {});
    const fixture = TestBed.createComponent(AdminCategoriesComponent);
    const component = fixture.componentInstance;
    fixture.detectChanges();

    const catAvecLivre = { id: 1, nom: 'Informatique', description: 'Dev' };
    http.expectOne('http://localhost:8080/categories').flush([catAvecLivre]);
    http.expectOne('http://localhost:8080/livres').flush([
      { id: 10, titre: 'Clean Code', auteur: 'Martin', isbn: '123', categorie: 'Informatique', disponibles: 2, total: 2, disponible: true, disponibilite: '2 / 2' },
    ]);

    component.confirmerSuppression(catAvecLivre);

    expect(component.afficherModalSuppression).toBe(false);
    expect(toastSpy).toHaveBeenCalledWith(
      'Impossible de supprimer "Informatique" : elle contient encore 1 livre(s).',
      'warning'
    );
  });

  it('supprime une catégorie vide', () => {
    const toastSpy = vi.spyOn(TestBed.inject(ToastService), 'show').mockImplementation(() => {});
    const fixture = TestBed.createComponent(AdminCategoriesComponent);
    const component = fixture.componentInstance;
    fixture.detectChanges();

    const catVide = { id: 2, nom: 'Vide', description: '' };
    http.expectOne('http://localhost:8080/categories').flush([catVide]);
    http.expectOne('http://localhost:8080/livres').flush([]);

    component.confirmerSuppression(catVide);
    expect(component.afficherModalSuppression).toBe(true);

    component.executerSuppression();
    const delReq = http.expectOne('http://localhost:8080/categories/2');
    expect(delReq.request.method).toBe('DELETE');
    delReq.flush({ message: 'Catégorie supprimée avec succès' });

    http.expectOne('http://localhost:8080/categories').flush([]);
    http.expectOne('http://localhost:8080/livres').flush([]);

    expect(toastSpy).toHaveBeenCalledWith('Catégorie "Vide" supprimée avec succès.', 'success');
  });
});
