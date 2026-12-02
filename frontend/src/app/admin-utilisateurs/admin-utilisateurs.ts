import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { finalize, timeout } from 'rxjs';
import { AuthService } from '../service/auth-service';
import { ToastService } from '../service/toast-service';
import { UtilisateurAdminItem } from '../model/auth';

@Component({
  selector: 'app-admin-utilisateurs',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './admin-utilisateurs.html',
  styleUrl: './admin-utilisateurs.css',
})
export class AdminUtilisateursComponent implements OnInit {
  utilisateurs: UtilisateurAdminItem[] = [];
  chargement = true;
  erreurMessage = '';

  rechercheTexte = '';
  filtreRole = ''; // '' | 'ADMIN' | 'LECTEUR'

  utilisateurCible: UtilisateurAdminItem | null = null;
  nouveauRoleCible: 'ADMIN' | 'LECTEUR' = 'ADMIN';
  afficherModalConfirmation = false;
  actionEnCours = false;

  constructor(
    public auth: AuthService,
    private toast: ToastService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.chargerUtilisateurs();
  }

  chargerUtilisateurs(): void {
    this.chargement = true;
    this.erreurMessage = '';
    this.cdr.detectChanges();

    this.auth
      .getUtilisateurs()
      .pipe(
        timeout(6000),
        finalize(() => {
          this.chargement = false;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: (data) => {
          this.utilisateurs = data || [];
          this.cdr.detectChanges();
        },
        error: (err) => {
          this.erreurMessage =
            err?.error?.message || err?.message || 'Erreur lors du chargement des utilisateurs.';
          this.toast.show(this.erreurMessage, 'danger');
          this.cdr.detectChanges();
        },
      });
  }

  get utilisateursFiltres(): UtilisateurAdminItem[] {
    const q = this.rechercheTexte.toLowerCase().trim();
    return this.utilisateurs.filter((u) => {
      const matchRole = !this.filtreRole || u.role === this.filtreRole;
      const matchTexte =
        !q ||
        (u.username && u.username.toLowerCase().includes(q)) ||
        (u.nom && u.nom.toLowerCase().includes(q)) ||
        (u.prenom && u.prenom.toLowerCase().includes(q));
      return matchRole && matchTexte;
    });
  }

  get totalAdmins(): number {
    return this.utilisateurs.filter((u) => u.role === 'ADMIN').length;
  }

  get totalLecteurs(): number {
    return this.utilisateurs.filter((u) => u.role === 'LECTEUR').length;
  }

  estMoiMeme(u: UtilisateurAdminItem): boolean {
    return u.username === this.auth.getUsername();
  }

  ouvrirConfirmation(u: UtilisateurAdminItem, role: 'ADMIN' | 'LECTEUR'): void {
    if (this.estMoiMeme(u) && role === 'LECTEUR') {
      this.toast.show('Vous ne pouvez pas rétrograder votre propre compte.', 'warning');
      return;
    }
    this.utilisateurCible = u;
    this.nouveauRoleCible = role;
    this.afficherModalConfirmation = true;
    this.cdr.detectChanges();
  }

  fermerModal(): void {
    this.afficherModalConfirmation = false;
    this.utilisateurCible = null;
    this.cdr.detectChanges();
  }

  confirmerChangementRole(): void {
    if (!this.utilisateurCible) return;

    this.actionEnCours = true;
    this.cdr.detectChanges();

    const cible = this.utilisateurCible;
    const role = this.nouveauRoleCible;

    this.auth
      .changerRole(cible.id, role)
      .pipe(
        finalize(() => {
          this.actionEnCours = false;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: (updated) => {
          const actionLabel =
            updated.role === 'ADMIN' ? 'promu Administrateur' : 'rétrogradé Lecteur';
          this.toast.show(`${updated.username} a été ${actionLabel}.`, 'success');
          this.fermerModal();
          this.chargerUtilisateurs();
        },
        error: (err) => {
          const msg = err?.error?.message || 'Impossible de modifier le rôle de cet utilisateur.';
          this.toast.show(msg, 'danger');
          this.fermerModal();
        },
      });
  }
}
