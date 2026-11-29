import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';
import { Login } from './login';
import { ToastService } from '../service/toast-service';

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

describe('Login', () => {
  let component: Login;
  let http: HttpTestingController;
  let router: Router;

  beforeEach(async () => {
    installFakeLocalStorage();
    await TestBed.configureTestingModule({
      imports: [Login],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    }).compileComponents();

    component = TestBed.createComponent(Login).componentInstance;
    http = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => http.verify());

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('connecte et redirige vers /home', () => {
    const navigate = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    component.credentials = { username: 'admin', password: 'admin123' };

    component.onSubmit();

    http.expectOne('http://localhost:8080/auth/login')
        .flush({ token: 'abc', username: 'admin', role: 'ADMIN' });
    expect(navigate).toHaveBeenCalledWith(['/home']);
  });

  it('affiche un toast en cas de mauvais identifiants', () => {
    const toast = vi.spyOn(TestBed.inject(ToastService), 'show').mockImplementation(() => {});
    component.credentials = { username: 'admin', password: 'faux' };

    component.onSubmit();

    http.expectOne('http://localhost:8080/auth/login')
        .flush({ message: 'Bad credentials' }, { status: 401, statusText: 'Unauthorized' });
    expect(toast).toHaveBeenCalledWith('Identifiants incorrects', 'danger');
  });
});