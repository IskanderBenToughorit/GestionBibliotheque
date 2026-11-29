import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../service/auth-service';
import { ToastService } from '../service/toast-service';
import { LoginRequest } from '../model/auth';

@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink],
  templateUrl: './login.html',
  styleUrl: './login.css'
})
export class Login {
  credentials: LoginRequest = { username: '', password: '' };

  constructor(
    private auth: AuthService,
    private router: Router,
    private toastService: ToastService
  ) {}

  onSubmit() {
    this.auth.login(this.credentials).subscribe({
      next: () => this.router.navigate(['/home']),
      error: () => this.toastService.show('Identifiants incorrects', 'danger')
    });
  }
}