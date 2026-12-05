import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { SiteSettingsService } from './services/site-settings.service';
import { NavbarComponent } from './components/navbar/navbar.component';
import { FooterComponent } from './components/footer/footer.component';
import { ToastContainerComponent } from './components/shared/toast-container/toast-container.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, NavbarComponent, FooterComponent, ToastContainerComponent],
  // Le menu est visible par tous : les visiteurs non connectés doivent pouvoir naviguer.
  template: `
    <a class="skip-link" href="#contenu">Aller au contenu</a>
    <app-navbar></app-navbar>
    <main class="main-content" id="contenu">
      <router-outlet></router-outlet>
    </main>
    <app-footer></app-footer>
    <app-toast-container></app-toast-container>
  `,
  styles: [`
    .main-content { min-height: calc(100vh - 72px); padding: 0 0 48px; margin: 0; }
  `]
})
export class AppComponent {
  constructor(settings: SiteSettingsService) { settings.load(); }
}
