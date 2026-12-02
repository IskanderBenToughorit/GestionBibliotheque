import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { finalize, timeout } from 'rxjs';
import { LivreService } from '../service/livre-service';
import { EmpruntItem } from '../model/livre';
import { ToastService } from '../service/toast-service';

@Component({
  selector: 'app-admin-emprunts',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './admin-emprunts.html',
  styleUrl: './admin-emprunts.css'
})
export class AdminEmpruntsComponent implements OnInit {
  emprunts: EmpruntItem[] = [];
  chargement = true;
  erreurMessage = '';

  // Filtres
  filtreStatut = ''; // '' | 'EN_COURS' | 'RETOURNE' | 'EN_RETARD'
  filtreRetardSeulement = false;
  rechercheTexte = '';

  enCoursActionId: number | null = null;

  constructor(
    private livreService: LivreService,
    private toast: ToastService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.chargerEmprunts();
  }

  chargerEmprunts(): void {
    this.chargement = true;
    this.erreurMessage = '';
    this.cdr.detectChanges();

    const retardParam = this.filtreRetardSeulement ? true : undefined;

    this.livreService.getTousLesEmprunts(this.filtreStatut, retardParam)
      .pipe(
        timeout(6000),
        finalize(() => {
          this.chargement = false;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: (data) => {
          this.emprunts = data || [];
          this.cdr.detectChanges();
        },
        error: (err) => {
          console.error('Erreur supervision emprunts :', err);
          this.erreurMessage = err?.error?.message || err?.message || 'Erreur lors de la récupération des emprunts';
          this.toast.show(this.erreurMessage, 'danger');
          this.cdr.detectChanges();
        }
      });
  }

  // Filtrage local en temps réel par nom utilisateur ou titre livre
  get empruntsFiltres(): EmpruntItem[] {
    if (!this.rechercheTexte.trim()) {
      return this.emprunts;
    }
    const q = this.rechercheTexte.toLowerCase().trim();
    return this.emprunts.filter(e =>
      (e.titreLivre && e.titreLivre.toLowerCase().includes(q)) ||
      (e.nomUtilisateur && e.nomUtilisateur.toLowerCase().includes(q))
    );
  }

  // Statistiques calculées
  get totalEmprunts(): number {
    return this.emprunts.length;
  }

  get totalEnCours(): number {
    return this.emprunts.filter(e => e.statut !== 'RETOURNE').length;
  }

  get totalRetards(): number {
    return this.emprunts.filter(e => e.enRetard && e.statut !== 'RETOURNE').length;
  }

  get totalRetournes(): number {
    return this.emprunts.filter(e => e.statut === 'RETOURNE').length;
  }

  filtrerParRetard(): void {
    this.filtreRetardSeulement = !this.filtreRetardSeulement;
    this.chargerEmprunts();
  }

  reinitialiser(): void {
    this.filtreStatut = '';
    this.filtreRetardSeulement = false;
    this.rechercheTexte = '';
    this.chargerEmprunts();
  }

  retourner(emprunt: EmpruntItem): void {
    if (emprunt.statut === 'RETOURNE') return;

    this.enCoursActionId = emprunt.id;
    this.cdr.detectChanges();

    this.livreService.retournerEmprunt(emprunt.id)
      .pipe(
        finalize(() => {
          this.enCoursActionId = null;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: () => {
          this.toast.show(`Emprunt #${emprunt.id} marqué comme retourné (Livre : ${emprunt.titreLivre}).`, 'success');
          this.chargerEmprunts();
        },
        error: (err) => {
          const msg = err?.error?.message || 'Impossible de marquer le retour de cet emprunt.';
          this.toast.show(msg, 'danger');
        }
      });
  }
}
