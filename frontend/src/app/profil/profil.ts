import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { finalize, timeout } from 'rxjs';
import { AuthService } from '../service/auth-service';
import { ToastService } from '../service/toast-service';
import { ProfilResponse, ProfilUpdateRequest } from '../model/auth';

@Component({
  selector: 'app-profil',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './profil.html',
  styleUrl: './profil.css',
})
export class ProfilComponent implements OnInit {
  profil: ProfilResponse | null = null;
  chargement = true;
  enregistrement = false;
  modeEdition = false;
  erreurMessage = '';

  formModel: ProfilUpdateRequest = {
    nom: '',
    prenom: '',
    email: '',
    tel: '',
    motDePasseActuel: '',
    nouveauMotDePasse: '',
  };

  constructor(
    private auth: AuthService,
    private toast: ToastService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.chargerProfil();
  }

  chargerProfil(): void {
    this.chargement = true;
    this.erreurMessage = '';
    this.cdr.detectChanges();

    this.auth
      .getProfil()
      .pipe(
        timeout(6000),
        finalize(() => {
          this.chargement = false;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: (data) => {
          this.profil = data;
          this.reinitialiserFormulaire();
          this.cdr.detectChanges();
        },
        error: (err) => {
          this.erreurMessage =
            err?.error?.message || err?.message || 'Erreur lors du chargement du profil.';
          this.toast.show(this.erreurMessage, 'danger');
          this.cdr.detectChanges();
        },
      });
  }

  activerEdition(): void {
    this.reinitialiserFormulaire();
    this.modeEdition = true;
    this.cdr.detectChanges();
  }

  annulerEdition(): void {
    this.modeEdition = false;
    this.reinitialiserFormulaire();
    this.cdr.detectChanges();
  }

  reinitialiserFormulaire(): void {
    if (!this.profil) return;
    const nomComplet = this.profil.prenom
      ? `${this.profil.prenom} ${this.profil.nom}`.trim()
      : (this.profil.nom || '');
    this.formModel = {
      nom: nomComplet,
      prenom: '',
      email: this.profil.email || '',
      tel: this.profil.tel || '',
      motDePasseActuel: '',
      nouveauMotDePasse: '',
    };
  }

  enregistrer(): void {
    if (!this.formModel.nom.trim() || !this.formModel.email.trim()) {
      this.toast.show('Le nom et l\'email sont obligatoires.', 'warning');
      return;
    }

    if (
      this.formModel.nouveauMotDePasse &&
      this.formModel.nouveauMotDePasse.trim().length > 0 &&
      this.formModel.nouveauMotDePasse.trim().length < 6
    ) {
      this.toast.show('Le nouveau mot de passe doit contenir au moins 6 caractères.', 'warning');
      return;
    }

    this.enregistrement = true;
    this.cdr.detectChanges();

    this.auth
      .updateProfil(this.formModel)
      .pipe(
        timeout(6000),
        finalize(() => {
          this.enregistrement = false;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: (updated) => {
          this.profil = updated;
          this.modeEdition = false;
          this.reinitialiserFormulaire();
          this.toast.show('Profil mis à jour avec succès !', 'success');
          this.cdr.detectChanges();
        },
        error: (err) => {
          const msg = err?.error?.message || 'Erreur lors de la mise à jour du profil.';
          this.toast.show(msg, 'danger');
        },
      });
  }
}
