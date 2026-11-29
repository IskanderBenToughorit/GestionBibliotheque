import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { Inscription } from './inscription';
import { AuthService } from '../service/auth-service';
import { ToastService } from '../service/toast-service';

describe('Inscription', () => {
  let component: Inscription;
  let fixture: ComponentFixture<Inscription>;
  let router: Router;
  const authMock = { registerLecteur: vi.fn() };
  const toastMock = { show: vi.fn() };

  beforeEach(async () => {
    vi.clearAllMocks();
    await TestBed.configureTestingModule({
      imports: [Inscription],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: authMock },
        { provide: ToastService, useValue: toastMock }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(Inscription);
    component = fixture.componentInstance;
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('inscription réussie : toast succès et redirection vers /login', () => {
    authMock.registerLecteur.mockReturnValue(of({ message: 'ok' }));
    component.onSubmit();
    expect(toastMock.show).toHaveBeenCalledWith('Compte créé avec succès, vous pouvez vous connecter', 'success');
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
  });

  it('inscription échouée : toast avec le message du backend', () => {
    authMock.registerLecteur.mockReturnValue(throwError(() => ({ error: { message: 'Email déjà utilisé' } })));
    component.onSubmit();
    expect(toastMock.show).toHaveBeenCalledWith('Email déjà utilisé', 'danger');
  });
});