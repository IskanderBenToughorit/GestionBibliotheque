import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { finalize, forkJoin, timeout } from 'rxjs';
import { AuthService } from '../service/auth-service';
import { LivreService } from '../service/livre-service';
import { ToastService } from '../service/toast-service';
import { EmpruntItem, LivreItem } from '../model/livre';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './home.html',
  styleUrl: './home.css',
})
export class Home implements OnInit {
  chargement = false;
  erreurMessage = '';
  enCoursActionId: number | null = null;

  readonly quotaMax = 3;

  // Données communes
  livres: LivreItem[] = [];
  totalCategories = 0;

  // Données Admin
  tousLesEmprunts: EmpruntItem[] = [];

  // Données Lecteur
  mesEmprunts: EmpruntItem[] = [];

  constructor(
    public auth: AuthService,
    private livreService: LivreService,
    private toast: ToastService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.chargerTableauDeBord();
  }

  get isAdmin(): boolean {
    return this.auth.getRole() === 'ROLE_ADMIN';
  }

  get isLecteur(): boolean {
    return this.auth.getRole() === 'ROLE_LECTEUR';
  }

  get username(): string {
    return this.auth.getNomComplet() || 'Utilisateur';
  }

  get roleLabel(): string {
    if (this.isAdmin) return 'Administrateur';
    if (this.isLecteur) return 'Lecteur';
    return 'Utilisateur';
  }

  // --- Statistiques Catalogue ---
  get totalTitres(): number {
    return this.livres.length;
  }

  get totalExemplaires(): number {
    return this.livres.reduce((sum, l) => sum + (l.total || 0), 0);
  }

  get totalDisponibles(): number {
    return this.livres.reduce((sum, l) => sum + (l.disponibles || 0), 0);
  }

  get totalEmpruntes(): number {
    return Math.max(0, this.totalExemplaires - this.totalDisponibles);
  }

  get livresDisponiblesCount(): number {
    return this.livres.filter(l => l.disponible && l.disponibles > 0).length;
  }

  get livresRupture(): LivreItem[] {
    return this.livres.filter(l => l.disponibles === 0);
  }

  get livresSuggeres(): LivreItem[] {
    return this.livres.filter(l => l.disponible && l.disponibles > 0).slice(0, 4);
  }

  // --- Statistiques Admin ---
  get adminEmpruntsEnCours(): EmpruntItem[] {
    return this.tousLesEmprunts.filter(e => e.statut !== 'RETOURNE');
  }

  get adminEmpruntsEnRetard(): EmpruntItem[] {
    return this.tousLesEmprunts.filter(e => e.enRetard && e.statut !== 'RETOURNE');
  }

  get adminEmpruntsRetournesCount(): number {
    return this.tousLesEmprunts.filter(e => e.statut === 'RETOURNE').length;
  }

  get adminEmpruntsPrioritaires(): EmpruntItem[] {
    const enRetard = this.adminEmpruntsEnRetard;
    if (enRetard.length > 0) {
      return enRetard.slice(0, 5);
    }
    return this.adminEmpruntsEnCours.slice(0, 5);
  }

  // --- Statistiques Lecteur ---
  get lecteurEmpruntsActifs(): EmpruntItem[] {
    return this.mesEmprunts.filter(e => e.statut !== 'RETOURNE');
  }

  get lecteurEmpruntsEnRetard(): EmpruntItem[] {
    return this.mesEmprunts.filter(e => e.enRetard && e.statut !== 'RETOURNE');
  }

  get lecteurEmpruntsRetournesCount(): number {
    return this.mesEmprunts.filter(e => e.statut === 'RETOURNE').length;
  }

  get quotaPourcentage(): number {
    return Math.min(100, Math.round((this.lecteurEmpruntsActifs.length / this.quotaMax) * 100));
  }

  chargerTableauDeBord(): void {
    if (!this.isAdmin && !this.isLecteur) {
      this.chargement = false;
      return;
    }

    this.chargement = true;
    this.erreurMessage = '';
    this.cdr.detectChanges();

    if (this.isAdmin) {
      forkJoin({
        livres: this.livreService.getLivres(),
        emprunts: this.livreService.getTousLesEmprunts(),
        categories: this.livreService.getCategories(),
      })
        .pipe(
          timeout(6000),
          finalize(() => {
            this.chargement = false;
            this.cdr.detectChanges();
          })
        )
        .subscribe({
          next: ({ livres, emprunts, categories }) => {
            this.livres = livres || [];
            this.tousLesEmprunts = emprunts || [];
            this.totalCategories = (categories || []).length;
            this.cdr.detectChanges();
          },
          error: (err) => {
            console.error('Erreur tableau de bord admin :', err);
            this.erreurMessage =
              err?.error?.message || err?.message || 'Erreur lors du chargement du tableau de bord.';
            this.toast.show(this.erreurMessage, 'danger');
            this.cdr.detectChanges();
          },
        });
    } else if (this.isLecteur) {
      forkJoin({
        livres: this.livreService.getLivres(),
        mesEmprunts: this.livreService.getMesEmprunts(),
      })
        .pipe(
          timeout(6000),
          finalize(() => {
            this.chargement = false;
            this.cdr.detectChanges();
          })
        )
        .subscribe({
          next: ({ livres, mesEmprunts }) => {
            this.livres = livres || [];
            this.mesEmprunts = mesEmprunts || [];
            this.cdr.detectChanges();
          },
          error: (err) => {
            console.error('Erreur tableau de bord lecteur :', err);
            this.erreurMessage =
              err?.error?.message || err?.message || 'Erreur lors du chargement du tableau de bord.';
            this.toast.show(this.erreurMessage, 'danger');
            this.cdr.detectChanges();
          },
        });
    }
  }

  retournerEmprunt(emprunt: EmpruntItem): void {
    if (emprunt.statut === 'RETOURNE') return;

    this.enCoursActionId = emprunt.id;
    this.cdr.detectChanges();

    this.livreService
      .retournerEmprunt(emprunt.id)
      .pipe(
        finalize(() => {
          this.enCoursActionId = null;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: () => {
          this.toast.show(`Le livre "${emprunt.titreLivre}" a bien été retourné.`, 'success');
          this.chargerTableauDeBord();
        },
        error: (err) => {
          const msg = err?.error?.message || 'Impossible de retourner cet emprunt.';
          this.toast.show(msg, 'danger');
        },
      });
  }
}
