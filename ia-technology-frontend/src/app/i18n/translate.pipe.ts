import { Pipe, PipeTransform } from '@angular/core';
import { TranslationService } from './translation.service';

/** {{ 'nav.accueil' | t }} */
@Pipe({ name: 't', standalone: true, pure: false })
export class TranslatePipe implements PipeTransform {
  constructor(private i18n: TranslationService) {}

  transform(key: string): string { return this.i18n.t(key); }
}
