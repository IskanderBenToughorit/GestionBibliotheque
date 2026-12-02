import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { finalize, timeout } from 'rxjs';
import { LivreService } from '../service/livre-service';
import { EmpruntItem } from '../model/livre';
import { ToastService } from '../service/toast-service';

@Component({
  selector: 'app-mon-espace',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './mon-espace.html',
  styleUrl: './mon-espace.css'
})
export class MonEspaceComponent implements OnInit {
  emprunts: EmpruntItem[] = [];
  chargement = true;
  erreurMessage = '';
  filtreStatut = '';
  enCoursActionId: number | null = null;

  constructor(
    private livreService: LivreService,
    private toast: ToastService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.chargerMesEmprunts();
  }

  chargerMesEmprunts(): void {
    this.chargement = true;
    this.erreurMessage = '';
    this.cdr.detectChanges();

    this.livreService.getMesEmprunts(this.filtreStatut)
      .pipe(
        timeout(5000),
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
          console.error('Erreur mes emprunts :', err);
          this.erreurMessage = err?.error?.message || err?.message || 'Erreur lors du chargement de vos emprunts.';
          this.toast.show(this.erreurMessage, 'danger');
          this.cdr.detectChanges();
        }
      });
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
          this.toast.show(`Le livre "${emprunt.titreLivre}" a bien été retourné !`, 'success');
          this.chargerMesEmprunts();
        },
        error: (err) => {
          const msg = err?.error?.message || 'Impossible de retourner cet emprunt.';
          this.toast.show(msg, 'danger');
        }
      });
  }
}
