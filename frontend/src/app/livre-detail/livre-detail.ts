import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize, timeout } from 'rxjs';
import { LivreService } from '../service/livre-service';
import { LivreDetail } from '../model/livre';
import { ToastService } from '../service/toast-service';
import { AuthService } from '../service/auth-service';

@Component({
  selector: 'app-livre-detail',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './livre-detail.html',
  styleUrl: './livre-detail.css'
})
export class LivreDetailComponent implements OnInit {
  livre: LivreDetail | null = null;
  chargement = true;
  erreurMessage = '';
  enCoursEmprunt = false;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private livreService: LivreService,
    private toast: ToastService,
    private cdr: ChangeDetectorRef,
    public auth: AuthService
  ) {}

  get isLecteur(): boolean {
    return this.auth.getRole() === 'ROLE_LECTEUR';
  }

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    const id = Number(idParam);
    if (!id) {
      this.erreurMessage = 'Identifiant de livre invalide.';
      this.chargement = false;
      return;
    }
    this.chargerDetail(id);
  }

  chargerDetail(id: number): void {
    this.chargement = true;
    this.erreurMessage = '';
    this.cdr.detectChanges();

    this.livreService.getLivreDetail(id)
      .pipe(
        timeout(5000),
        finalize(() => {
          this.chargement = false;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: (data) => {
          this.livre = data;
          this.cdr.detectChanges();
        },
        error: (err) => {
          console.error('Erreur détail livre :', err);
          this.erreurMessage = err?.error?.message || err?.message || 'Erreur lors du chargement des détails du livre.';
          this.toast.show(this.erreurMessage, 'danger');
          this.cdr.detectChanges();
        }
      });
  }

  emprunter(): void {
    if (!this.livre) return;
    if (!this.livre.disponible || this.livre.quantiteDisponible <= 0) {
      this.toast.show('Ce livre n\'est plus disponible en stock.', 'warning');
      return;
    }

    this.enCoursEmprunt = true;
    this.cdr.detectChanges();

    this.livreService.emprunter(this.livre.id)
      .pipe(
        finalize(() => {
          this.enCoursEmprunt = false;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: (emprunt) => {
          this.toast.show(`Emprunt réussi ! À retourner avant le ${emprunt.dateRetourPrevue}.`, 'success');
          this.chargerDetail(this.livre!.id);
        },
        error: (err) => {
          const msg = err?.error?.message || 'Impossible d\'effectuer l\'emprunt.';
          this.toast.show(msg, 'danger');
        }
      });
  }
}
