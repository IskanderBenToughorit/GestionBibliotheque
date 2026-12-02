import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { finalize, forkJoin, timeout } from 'rxjs';
import { LivreService } from '../service/livre-service';
import { CategorieItem, CategorieRequest, LivreItem } from '../model/livre';
import { ToastService } from '../service/toast-service';

@Component({
  selector: 'app-admin-categories',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './admin-categories.html',
  styleUrl: './admin-categories.css',
})
export class AdminCategoriesComponent implements OnInit {
  categories: CategorieItem[] = [];
  livres: LivreItem[] = [];
  chargement = true;
  erreurMessage = '';
  rechercheTexte = '';

  // Modal création / modification
  afficherModal = false;
  modeEdition = false;
  categorieEnCoursId: number | null = null;
  chargementFormulaire = false;

  formModel: CategorieRequest = {
    nom: '',
    description: '',
  };

  // Modal suppression
  categorieASupprimer: CategorieItem | null = null;
  afficherModalSuppression = false;
  suppressionEnCours = false;

  constructor(
    private livreService: LivreService,
    private toast: ToastService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.chargerDonnees();
  }

  chargerDonnees(): void {
    this.chargement = true;
    this.erreurMessage = '';
    this.cdr.detectChanges();

    forkJoin({
      categories: this.livreService.getCategories(),
      livres: this.livreService.getLivres(),
    })
      .pipe(
        timeout(6000),
        finalize(() => {
          this.chargement = false;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: ({ categories, livres }) => {
          this.categories = categories || [];
          this.livres = livres || [];
          this.cdr.detectChanges();
        },
        error: (err) => {
          this.erreurMessage =
            err?.error?.message || err?.message || 'Erreur lors du chargement des catégories.';
          this.toast.show(this.erreurMessage, 'danger');
          this.cdr.detectChanges();
        },
      });
  }

  get categoriesFiltrees(): CategorieItem[] {
    if (!this.rechercheTexte.trim()) {
      return this.categories;
    }
    const q = this.rechercheTexte.toLowerCase().trim();
    return this.categories.filter(
      (c) =>
        (c.nom && c.nom.toLowerCase().includes(q)) ||
        (c.description && c.description.toLowerCase().includes(q))
    );
  }

  compterLivres(nomCategorie: string): number {
    return this.livres.filter((l) => l.categorie === nomCategorie).length;
  }

  get totalCategoriesVides(): number {
    return this.categories.filter((c) => this.compterLivres(c.nom) === 0).length;
  }

  ouvrirModalCreation(): void {
    this.modeEdition = false;
    this.categorieEnCoursId = null;
    this.formModel = {
      nom: '',
      description: '',
    };
    this.afficherModal = true;
    this.cdr.detectChanges();
  }

  ouvrirModalEdition(categorie: CategorieItem): void {
    this.modeEdition = true;
    this.categorieEnCoursId = categorie.id;
    this.formModel = {
      nom: categorie.nom,
      description: categorie.description || '',
    };
    this.afficherModal = true;
    this.cdr.detectChanges();
  }

  fermerModal(): void {
    this.afficherModal = false;
    this.cdr.detectChanges();
  }

  enregistrerCategorie(): void {
    if (!this.formModel.nom.trim()) {
      this.toast.show('Le nom de la catégorie est obligatoire.', 'warning');
      return;
    }

    this.chargementFormulaire = true;
    this.cdr.detectChanges();

    const payload: CategorieRequest = {
      nom: this.formModel.nom.trim(),
      description: this.formModel.description?.trim() || '',
    };

    const obs$ =
      this.modeEdition && this.categorieEnCoursId
        ? this.livreService.modifierCategorie(this.categorieEnCoursId, payload)
        : this.livreService.creerCategorie(payload);

    obs$
      .pipe(
        finalize(() => {
          this.chargementFormulaire = false;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: () => {
          this.toast.show(
            this.modeEdition
              ? `Catégorie "${payload.nom}" modifiée avec succès !`
              : `Catégorie "${payload.nom}" ajoutée avec succès !`,
            'success'
          );
          this.fermerModal();
          this.chargerDonnees();
        },
        error: (err) => {
          const msg = err?.error?.message || 'Erreur lors de l\'enregistrement de la catégorie.';
          this.toast.show(msg, 'danger');
        },
      });
  }

  confirmerSuppression(categorie: CategorieItem): void {
    if (this.compterLivres(categorie.nom) > 0) {
      this.toast.show(
        `Impossible de supprimer "${categorie.nom}" : elle contient encore ${this.compterLivres(categorie.nom)} livre(s).`,
        'warning'
      );
      return;
    }
    this.categorieASupprimer = categorie;
    this.afficherModalSuppression = true;
    this.cdr.detectChanges();
  }

  fermerModalSuppression(): void {
    this.afficherModalSuppression = false;
    this.categorieASupprimer = null;
    this.cdr.detectChanges();
  }

  executerSuppression(): void {
    if (!this.categorieASupprimer) return;

    this.suppressionEnCours = true;
    this.cdr.detectChanges();

    const nomSupprime = this.categorieASupprimer.nom;
    this.livreService
      .supprimerCategorie(this.categorieASupprimer.id)
      .pipe(
        finalize(() => {
          this.suppressionEnCours = false;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: () => {
          this.toast.show(`Catégorie "${nomSupprime}" supprimée avec succès.`, 'success');
          this.fermerModalSuppression();
          this.chargerDonnees();
        },
        error: (err) => {
          const msg =
            err?.error?.message ||
            'Impossible de supprimer cette catégorie car elle possède des livres.';
          this.toast.show(msg, 'danger');
          this.fermerModalSuppression();
        },
      });
  }
}
