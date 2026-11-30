import { Component, HostListener, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, RouterLinkActive, Router } from '@angular/router';
import { Observable } from 'rxjs';
import { AuthService } from '../../services/auth.service';
import { JwtResponse } from '../../models/auth.model';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive],
  templateUrl: './navbar.component.html',
  styleUrls: ['./navbar.component.scss']
})
export class NavbarComponent {
  currentUser$: Observable<JwtResponse | null>;
  menuOpen = false;
  opened: 'labo' | 'admin' | 'user' | null = null;

  constructor(private authService: AuthService, private router: Router) {
    this.currentUser$ = this.authService.currentUser$;
  }

  get isAdmin(): boolean { return this.authService.isAdmin(); }
  get isModerator(): boolean { return this.authService.isModerator(); }

  getInitials(username: string): string {
    return username ? username.substring(0, 2).toUpperCase() : '?';
  }

  toggle(name: 'labo' | 'admin' | 'user', event: Event): void {
    event.stopPropagation();
    this.opened = this.opened === name ? null : name;
  }

  /** Un clic ailleurs ou la touche Échap referme les sous-menus. */
  @HostListener('document:click')
  @HostListener('document:keydown.escape')
  closePanels(): void { this.opened = null; }

  close(): void {
    this.opened = null;
    this.menuOpen = false;
  }

  logout(): void {
    this.close();
    this.authService.logout();
    this.router.navigate(['/home']);
  }
}
