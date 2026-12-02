import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { finalize, timeout } from 'rxjs';
import { LivreService } from '../service/livre-service';
import { LivreFiltres, LivreItem } from '../model/livre';
import { ToastService } from '../service/toast-service';
import { AuthService } from '../service/auth-service';

@Component({
  selector: 'app-catalogue',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './catalogue.html',
  styleUrl: './catalogue.css'
})
export class CatalogueComponent implements OnInit {
  livres: LivreItem[] = [];
  chargement = false;
  erreurMessage = '';

  // Filtres
  motCle = '';
  auteur = '';
  categorie = '';
  disponibleOption = 'tous'; // 'tous' | 'oui' | 'non'

  constructor(
    private livreService: LivreService,
    private toast: ToastService,
    private cdr: ChangeDetectorRef,
    public auth: AuthService
  ) {}

  get isLecteur(): boolean {
    return this.auth.getRole() === 'ROLE_LECTEUR';
  }

  ngOnInit(): void {
    this.rechercher();
  }

  rechercher(): void {
    this.chargement = true;
    this.erreurMessage = '';
    this.cdr.detectChanges();

    const filtres: LivreFiltres = {
      motCle: this.motCle,
      auteur: this.auteur,
      categorie: this.categorie
    };

    if (this.disponibleOption === 'oui') {
      filtres.disponible = true;
    } else if (this.disponibleOption === 'non') {
      filtres.disponible = false;
    }

    this.livreService.getLivres(filtres)
      .pipe(
        timeout(5000), // Sécurité : arrêt automatique après 5 secondes max
        finalize(() => {
          this.chargement = false;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: (data) => {
          this.livres = data || [];
          this.cdr.detectChanges();
        },
        error: (err) => {
          console.error('Erreur catalogue :', err);
          this.erreurMessage = err?.error?.message || err?.message || 'Erreur lors de la récupération des livres';
          this.toast.show(this.erreurMessage, 'danger');
          this.cdr.detectChanges();
        }
      });
  }

  reinitialiser(): void {
    this.motCle = '';
    this.auteur = '';
    this.categorie = '';
    this.disponibleOption = 'tous';
    this.rechercher();
  }

  emprunter(livre: LivreItem): void {
    if (!livre.disponible || livre.disponibles <= 0) {
      this.toast.show('Ce livre n\'est pas disponible actuellement.', 'warning');
      return;
    }

    this.livreService.emprunter(livre.id).subscribe({
      next: () => {
        this.toast.show(`Emprunt réussi pour "${livre.titre}" !`, 'success');
        this.rechercher();
      },
      error: (err) => {
        const msg = err?.error?.message || 'Impossible d\'emprunter ce livre';
        this.toast.show(msg, 'danger');
      }
    });
  }
}
