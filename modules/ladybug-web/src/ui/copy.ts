/**
  Copyright (C) 2026  Frédéric Lanic frederic.lanic@outlook.fr

  This program is free software: you can redistribute it and/or modify
  it under the terms of the GNU General Public License as published by
  the Free Software Foundation, either version 3 of the License, or
  any later version.

  This program is distributed in the hope that it will be useful,
  but WITHOUT ANY WARRANTY; without even the implied warranty of
  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  GNU General Public License for more details.

  You should have received a copy of the GNU General Public License
  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
/** Copier un texte dans le presse-papiers. */

/** Ce qu'il faut de la page pour copier à l'ancienne. */
export interface CopyPage {
  createElement(tag: 'textarea'): HTMLTextAreaElement;
  body: Pick<HTMLElement, 'append'>;
  execCommand(command: 'copy'): boolean;
}

/**
 * Le navigateur n'offre son presse-papiers qu'en https ou sur localhost. Par l'adresse réseau d'un
 * PC, en http, il reste l'ancienne façon : sélectionner le texte dans un champ, puis copier.
 *
 * @returns vrai si le texte est copié
 */
export async function copyText(
  text: string,
  clipboard: Pick<Clipboard, 'writeText'> | undefined,
  page: CopyPage,
): Promise<boolean> {
  if (clipboard) {
    try {
      await clipboard.writeText(text);
      return true;
    } catch {
      // refusé : on essaie l'ancienne façon
    }
  }
  const field = page.createElement('textarea');
  field.value = text;
  page.body.append(field);
  try {
    field.select();
    return page.execCommand('copy');
  } finally {
    field.remove();
  }
}
