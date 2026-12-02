import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../service/auth-service';

@Component({
  selector: 'app-header',
  standalone: true,
  imports: [RouterLink, RouterLinkActive],
  templateUrl: './header.html',
  styleUrl: './header.css'
})
export class Header {
  menuOuvert = false;
  dropdownOuvert = false;

  constructor(public auth: AuthService) {}

  toggleMenu(): void {
    this.menuOuvert = !this.menuOuvert;
  }

  toggleDropdown(): void {
    this.dropdownOuvert = !this.dropdownOuvert;
  }

  fermerMenu(): void {
    this.menuOuvert = false;
    this.dropdownOuvert = false;
  }

  logout() {
    this.fermerMenu();
    this.auth.logout();
  }
}
