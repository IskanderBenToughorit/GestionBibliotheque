import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { finalize, timeout } from 'rxjs';
import { LivreService } from '../service/livre-service';
import { CategorieItem, LivreItem, LivreRequest } from '../model/livre';
import { ToastService } from '../service/toast-service';

@Component({
  selector: 'app-admin-livres',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './admin-livres.html',
  styleUrl: './admin-livres.css'
})
export class AdminLivresComponent implements OnInit {
  livres: LivreItem[] = [];
  categories: CategorieItem[] = [];
  chargement = true;
  erreurMessage = '';

  // Recherche rapide
  rechercheTexte = '';

  // Modal / Formulaire
  afficherModal = false;
  modeEdition = false;
  livreEnCoursId: number | null = null;
  chargementFormulaire = false;

  formModel: LivreRequest = {
    titre: '',
    auteur: '',
    isbn: '',
    categorieId: 0,
    resume: '',
    quantiteTotal: 1
  };

  // Suppression
  livreASupprimer: LivreItem | null = null;
  afficherModalSuppression = false;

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

    this.livreService.getCategories().subscribe({
      next: (cats) => {
        this.categories = cats || [];
      },
      error: (err) => {
        console.error('Erreur chargement catégories', err);
      }
    });

    this.livreService.getLivres()
      .pipe(
        timeout(6000),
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
          this.erreurMessage = err?.error?.message || 'Erreur lors du chargement des livres';
          this.toast.show(this.erreurMessage, 'danger');
          this.cdr.detectChanges();
        }
      });
  }

  get livresFiltres(): LivreItem[] {
    if (!this.rechercheTexte.trim()) {
      return this.livres;
    }
    const q = this.rechercheTexte.toLowerCase().trim();
    return this.livres.filter(l =>
      (l.titre && l.titre.toLowerCase().includes(q)) ||
      (l.auteur && l.auteur.toLowerCase().includes(q)) ||
      (l.isbn && l.isbn.toLowerCase().includes(q)) ||
      (l.categorie && l.categorie.toLowerCase().includes(q))
    );
  }

  // Statistiques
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
    return this.totalExemplaires - this.totalDisponibles;
  }

  // Ouverture du modal création
  ouvrirModalCreation(): void {
    this.modeEdition = false;
    this.livreEnCoursId = null;
    this.formModel = {
      titre: '',
      auteur: '',
      isbn: '',
      categorieId: this.categories.length > 0 ? this.categories[0].id : 0,
      resume: '',
      quantiteTotal: 1
    };
    this.afficherModal = true;
    this.cdr.detectChanges();
  }

  // Ouverture du modal modification
  ouvrirModalEdition(livre: LivreItem): void {
    this.modeEdition = true;
    this.livreEnCoursId = livre.id;
    this.chargementFormulaire = true;
    this.afficherModal = true;
    this.cdr.detectChanges();

    this.livreService.getLivreDetail(livre.id).subscribe({
      next: (detail) => {
        // Trouver la catégorie correspondante
        const cat = this.categories.find(c => c.nom === detail.categorie);
        this.formModel = {
          titre: detail.titre,
          auteur: detail.auteur,
          isbn: detail.isbn,
          categorieId: cat ? cat.id : (this.categories[0]?.id || 0),
          resume: detail.resume || '',
          quantiteTotal: detail.quantiteTotal
        };
        this.chargementFormulaire = false;
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.chargementFormulaire = false;
        this.toast.show(err?.error?.message || 'Erreur lors du chargement des détails', 'danger');
        this.fermerModal();
      }
    });
  }

  fermerModal(): void {
    this.afficherModal = false;
    this.cdr.detectChanges();
  }

  enregistrerLivre(): void {
    if (!this.formModel.titre.trim() || !this.formModel.auteur.trim() || !this.formModel.isbn.trim()) {
      this.toast.show('Veuillez remplir tous les champs obligatoires (Titre, Auteur, ISBN).', 'warning');
      return;
    }

    if (!this.formModel.categorieId) {
      this.toast.show('Veuillez sélectionner une catégorie.', 'warning');
      return;
    }

    if (this.formModel.quantiteTotal < 0) {
      this.toast.show('La quantité totale doit être supérieure ou égale à 0.', 'warning');
      return;
    }

    this.chargementFormulaire = true;

    if (this.modeEdition && this.livreEnCoursId) {
      this.livreService.modifierLivre(this.livreEnCoursId, this.formModel)
        .pipe(finalize(() => { this.chargementFormulaire = false; this.cdr.detectChanges(); }))
        .subscribe({
          next: () => {
            this.toast.show(`Livre "${this.formModel.titre}" modifié avec succès !`, 'success');
            this.fermerModal();
            this.chargerDonnees();
          },
          error: (err) => {
            const msg = err?.error?.message || 'Erreur lors de la modification du livre';
            this.toast.show(msg, 'danger');
          }
        });
    } else {
      this.livreService.creerLivre(this.formModel)
        .pipe(finalize(() => { this.chargementFormulaire = false; this.cdr.detectChanges(); }))
        .subscribe({
          next: () => {
            this.toast.show(`Livre "${this.formModel.titre}" créé avec succès !`, 'success');
            this.fermerModal();
            this.chargerDonnees();
          },
          error: (err) => {
            const msg = err?.error?.message || 'Erreur lors de la création du livre';
            this.toast.show(msg, 'danger');
          }
        });
    }
  }

  // Confirmation suppression
  confirmerSuppression(livre: LivreItem): void {
    this.livreASupprimer = livre;
    this.afficherModalSuppression = true;
    this.cdr.detectChanges();
  }

  fermerModalSuppression(): void {
    this.afficherModalSuppression = false;
    this.livreASupprimer = null;
    this.cdr.detectChanges();
  }

  executerSuppression(): void {
    if (!this.livreASupprimer) return;

    this.livreService.supprimerLivre(this.livreASupprimer.id).subscribe({
      next: () => {
        this.toast.show(`Livre "${this.livreASupprimer?.titre}" supprimé avec succès.`, 'success');
        this.fermerModalSuppression();
        this.chargerDonnees();
      },
      error: (err) => {
        const msg = err?.error?.message || 'Impossible de supprimer ce livre (vérifiez s\'il a des emprunts associés).';
        this.toast.show(msg, 'danger');
        this.fermerModalSuppression();
      }
    });
  }
}
