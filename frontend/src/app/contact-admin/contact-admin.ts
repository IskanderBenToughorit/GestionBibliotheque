import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { finalize, timeout } from 'rxjs';
import { AuthService } from '../service/auth-service';
import { ToastService } from '../service/toast-service';
import { UtilisateurAdminItem } from '../model/auth';

@Component({
  selector: 'app-contact-admin',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './contact-admin.html',
  styleUrl: './contact-admin.css',
})
export class ContactAdminComponent implements OnInit {
  admins: UtilisateurAdminItem[] = [];
  chargement = true;
  erreurMessage = '';

  constructor(
    private auth: AuthService,
    private toast: ToastService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.chargerAdmins();
  }

  chargerAdmins(): void {
    this.chargement = true;
    this.erreurMessage = '';
    this.cdr.detectChanges();

    this.auth
      .getAdmins()
      .pipe(
        timeout(6000),
        finalize(() => {
          this.chargement = false;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: (data) => {
          this.admins = data || [];
          this.cdr.detectChanges();
        },
        error: (err) => {
          this.erreurMessage =
            err?.error?.message || err?.message || 'Erreur lors du chargement des coordonnées administrateur.';
          this.toast.show(this.erreurMessage, 'danger');
          this.cdr.detectChanges();
        },
      });
  }
}
