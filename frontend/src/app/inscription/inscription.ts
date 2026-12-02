import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../service/auth-service';
import { ToastService } from '../service/toast-service';
import { RegisterLecteurRequest } from '../model/auth';

@Component({
  selector: 'app-inscription',
  imports: [FormsModule, RouterLink],
  templateUrl: './inscription.html',
  styleUrl: './inscription.css'
})
export class Inscription {
  request: RegisterLecteurRequest = { nom: '', email: '', motDePasse: '', tel: '' };

  constructor(
    private auth: AuthService,
    private router: Router,
    private toastService: ToastService
  ) {}

  onSubmit() {
    this.auth.registerLecteur(this.request).subscribe({
      next: () => {
        this.toastService.show('Compte créé avec succès, vous pouvez vous connecter', 'success');
        this.router.navigate(['/login']);
      },
      error: (err) => {
        const erreurs = err.error?.validationErrors;
        const message = erreurs
          ? Object.values(erreurs).join(', ')
          : (err.error?.message || "Erreur lors de l'inscription");
        this.toastService.show(message, 'danger');
      }
    });
  }
}