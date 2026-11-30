import { Component, ElementRef, SecurityContext, ViewChild, forwardRef } from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';
import { DomSanitizer } from '@angular/platform-browser';

/** Éditeur de texte riche minimal, sans dépendance externe. La valeur est du HTML assaini. */
@Component({
  selector: 'app-rich-editor',
  standalone: true,
  providers: [{ provide: NG_VALUE_ACCESSOR, useExisting: forwardRef(() => RichEditorComponent), multi: true }],
  template: `
    <div class="tools" role="toolbar" aria-label="Mise en forme">
      <button type="button" (mousedown)="$event.preventDefault()" (click)="run('bold')"><b>Gras</b></button>
      <button type="button" (mousedown)="$event.preventDefault()" (click)="run('italic')"><i>Italique</i></button>
      <button type="button" (mousedown)="$event.preventDefault()" (click)="run('insertUnorderedList')">• Liste</button>
      <button type="button" (mousedown)="$event.preventDefault()" (click)="run('formatBlock', 'h3')">Titre</button>
      <button type="button" (mousedown)="$event.preventDefault()" (click)="run('formatBlock', 'p')">Paragraphe</button>
    </div>
    <div #area class="area" contenteditable="true" role="textbox" aria-multiline="true" aria-label="Texte"
         (input)="emit()" (blur)="touched()" (paste)="paste($event)"></div>`,
  styles: [`
    .tools { display: flex; flex-wrap: wrap; gap: 4px; margin-bottom: 6px; }
    .tools button { border: 1px solid var(--color-border); background: #fff; border-radius: var(--radius-sm); padding: 4px 10px; cursor: pointer; }
    .area { min-height: 160px; border: 1px solid var(--color-border); border-radius: var(--radius-md); padding: 12px; background: #fff; }
  `]
})
export class RichEditorComponent implements ControlValueAccessor {
  @ViewChild('area', { static: true }) area!: ElementRef<HTMLDivElement>;
  private changed: (value: string) => void = () => {};
  touched: () => void = () => {};

  constructor(private sanitizer: DomSanitizer) {}

  writeValue(value: string | null): void {
    let html = value ?? '';
    // Ancien texte simple : on l'échappe et on garde les retours à la ligne.
    if (!/<\/?(p|br|b|i|strong|em|u|ul|ol|li|h[1-6]|div|span|a)\b[^>]*>/i.test(html)) {
      html = html.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/\n/g, '<br>');
    }
    this.area.nativeElement.innerHTML = this.sanitizer.sanitize(SecurityContext.HTML, html) ?? '';
  }

  registerOnChange(fn: (value: string) => void): void { this.changed = fn; }
  registerOnTouched(fn: () => void): void { this.touched = fn; }

  run(command: string, value?: string): void {
    this.area.nativeElement.focus();
    document.execCommand(command, false, value);
    this.emit();
  }

  /** Le collage est réduit au texte brut pour ne pas importer de mise en forme inconnue. */
  paste(event: ClipboardEvent): void {
    event.preventDefault();
    document.execCommand('insertText', false, event.clipboardData?.getData('text/plain') ?? '');
  }

  emit(): void {
    const el = this.area.nativeElement;
    this.changed(el.textContent?.trim() ? el.innerHTML : '');
  }
}
