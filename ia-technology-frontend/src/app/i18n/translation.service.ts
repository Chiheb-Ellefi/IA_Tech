import { Injectable } from '@angular/core';
import { FR } from './fr';
import { EN } from './en';

export type Langue = 'fr' | 'en';
const DICTIONNAIRES: Record<Langue, Record<string, string>> = { fr: FR, en: EN };

/**
 * Architecture i18n (§5.2.4) : les chaînes sont externalisées dans i18n/fr.ts et i18n/en.ts.
 * Le français reste la langue principale ; une clé non traduite s'affiche en français.
 */
@Injectable({ providedIn: 'root' })
export class TranslationService {
  langue: Langue = 'fr';

  constructor() {
    let saved: string | null = null;
    try { saved = localStorage.getItem('langue'); } catch { /* stockage indisponible */ }
    this.use(saved === 'en' ? 'en' : 'fr');
  }

  use(langue: Langue): void {
    this.langue = langue;
    document.documentElement.lang = langue;
    try { localStorage.setItem('langue', langue); } catch { /* stockage indisponible */ }
  }

  t(key: string): string {
    return DICTIONNAIRES[this.langue][key] ?? FR[key] ?? key;
  }
}
