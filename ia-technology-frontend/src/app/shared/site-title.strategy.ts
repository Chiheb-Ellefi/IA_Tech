import { Injectable } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { RouterStateSnapshot, TitleStrategy } from '@angular/router';
import { SiteSettingsService } from '../services/site-settings.service';

/** Titre de l'onglet par page (SEO, §4.3.6) : « Page — nom du site ». */
@Injectable({ providedIn: 'root' })
export class SiteTitleStrategy extends TitleStrategy {
  constructor(private title: Title, private settings: SiteSettingsService) { super(); }

  override updateTitle(snapshot: RouterStateSnapshot): void {
    const page = this.buildTitle(snapshot);
    const site = this.settings.current.seoTitre || this.settings.name;
    this.title.setTitle(page ? `${page} — ${site}` : site);
  }
}
