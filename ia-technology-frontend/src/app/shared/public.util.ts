import { Publication } from '../models/publication.model';

export const LABEL_TYPE_PUB: Record<string, string> = {
  ARTICLE: 'Article de journal',
  CONFERENCE: 'Conférence internationale',
  CONFERENCE_NATIONALE: 'Conférence nationale',
  CHAPITRE: "Chapitre d'ouvrage",
  OUVRAGE: 'Ouvrage',
  THESE: 'Thèse',
  RAPPORT: 'Rapport technique'
};

/** Minuscules sans accents, pour des filtres tolérants. */
export const normalize = (s: unknown): string =>
  String(s ?? '').normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();

/** Tous les mots saisis doivent être présents, dans n'importe quel ordre. */
export function matches(query: string, ...fields: unknown[]): boolean {
  const text = normalize(fields.join(' '));
  return normalize(query).split(/\s+/).every(word => text.includes(word));
}

/** HTML déjà saisi : inchangé. Ancien texte simple : échappé, retours à la ligne conservés. */
export function textToHtml(value: string | null | undefined): string {
  const text = value ?? '';
  if (/<\/?(p|br|b|i|strong|em|u|ul|ol|li|h[1-6]|div|span|a)\b[^>]*>/i.test(text)) return text;
  return text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/\n/g, '<br>');
}

export const yearOf = (p: Publication): number =>
  p.annee || (p.datePublication ? new Date(p.datePublication).getFullYear() : 0);

export function authorsOf(p: Publication): string {
  return p.auteursTexte?.trim() || (p.chercheurs ?? []).map(c => `${c.prenom} ${c.nom}`).join(', ');
}

export const doiUrl = (doi: string): string => doi.startsWith('http') ? doi : `https://doi.org/${doi}`;

/** Couleur du badge de classement : Q1 / A en vert, A* en or, le reste en gris-bleu. */
export function rankClass(rank?: string | null): string {
  const r = (rank || '').toUpperCase().trim();
  if (r === 'A*') return 'rank gold';
  if (r === 'Q1' || r === 'A') return 'rank good';
  if (r === 'Q2' || r === 'B') return 'rank mid';
  return 'rank';
}

export function toBibtex(list: Publication[]): string {
  const kinds: Record<string, string> = { ARTICLE: 'article', CONFERENCE: 'inproceedings', CONFERENCE_NATIONALE: 'inproceedings',
    CHAPITRE: 'incollection', OUVRAGE: 'book', THESE: 'phdthesis', RAPPORT: 'techreport' };
  const clean = (v: string) => v.replace(/[{}\\]/g, '');
  return list.map(p => {
    const kind = kinds[p.type] || 'misc';
    const venueKey = kind === 'article' ? 'journal' : kind === 'phdthesis' ? 'school' : kind === 'techreport' ? 'institution' : 'booktitle';
    const authors = authorsOf(p).split(/\s*[,;]\s*/).filter(Boolean).join(' and ');
    const fields: [string, string][] = [['title', p.titre], ['author', authors], ['year', String(yearOf(p) || '')],
      [venueKey, p.venue || ''], ['publisher', p.editeur || ''], ['doi', p.doi || '']];
    return `@${kind}{limtic${p.id},\n` + fields.filter(f => f[1]).map(([k, v]) => `  ${k} = {${clean(v)}}`).join(',\n') + '\n}';
  }).join('\n\n');
}

export function toCsv(list: Publication[]): string {
  // Une cellule commençant par = + - @ serait exécutée comme formule par un tableur.
  const cell = (v: unknown) => {
    let s = String(v ?? '');
    if (/^[=+\-@]/.test(s)) s = "'" + s;
    return `"${s.replace(/"/g, '""')}"`;
  };
  const rows = [['Titre', 'Auteurs', 'Année', 'Type', 'Journal / conférence', 'Classement', 'DOI'],
    ...list.map(p => [p.titre, authorsOf(p), yearOf(p) || '', LABEL_TYPE_PUB[p.type] || p.type, p.venue, p.classement, p.doi])];
  return '﻿' + rows.map(r => r.map(cell).join(';')).join('\r\n');
}

export function download(name: string, content: string, mime: string): void {
  const url = URL.createObjectURL(new Blob([content], { type: `${mime};charset=utf-8` }));
  const a = document.createElement('a');
  a.href = url;
  a.download = name;
  a.click();
  URL.revokeObjectURL(url);
}
