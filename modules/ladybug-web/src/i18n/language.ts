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
/** La langue de la page : celle choisie dans les Paramètres, sinon celle du navigateur. */
import { TEXTS, type Key } from './dictionary';

export type Language = 'en' | 'fr';

const STORAGE_KEY = 'ladybug.language';

let language: Language = 'en';
const listeners: (() => void)[] = [];

export function currentLanguage(): Language {
  return language;
}

/** Change la langue ; tout ce qui s'est abonné se réécrit. */
export function setLanguage(next: Language): void {
  language = next;
  listeners.forEach((listener) => listener());
}

export function onLanguageChange(listener: () => void): void {
  listeners.push(listener);
}

/** Le texte de cette clé ; « {0} » devient la valeur donnée. */
export function t(key: Key, value: string | number = ''): string {
  return TEXTS[key][language === 'fr' ? 1 : 0].replace('{0}', String(value));
}

/** Le français pour un navigateur en français, l'anglais pour tous les autres. */
export function detectLanguage(stored: string | null, browser: string | undefined): Language {
  if (stored === 'en' || stored === 'fr') {
    return stored;
  }
  return browser?.toLowerCase().startsWith('fr') ? 'fr' : 'en';
}

type Select = Pick<HTMLSelectElement, 'value' | 'addEventListener'>;

/** Règle la langue de départ et branche la liste des Paramètres. */
export function startLanguage(select: Select, storage: () => Storage, browser: string | undefined): void {
  let stored: string | null = null;
  // le stockage peut être interdit (navigation privée)
  try {
    stored = storage().getItem(STORAGE_KEY);
  } catch {
    stored = null;
  }
  setLanguage(detectLanguage(stored, browser));
  select.value = language;
  select.addEventListener('change', () => {
    try {
      storage().setItem(STORAGE_KEY, select.value);
    } catch {
      // le choix ne vaudra que pour cette visite
    }
    setLanguage(select.value === 'fr' ? 'fr' : 'en');
  });
}

/** Un élément de index.html qui porte la clé de son texte. */
export interface Translated {
  textContent: string | null;
  title?: string;
  ariaLabel?: string | null;
  getAttribute(name: string): string | null;
}

/**
 * Écrit les textes fixes de la page : « data-i18n » donne le texte de l'élément,
 * « data-i18n-label » son nom pour les lecteurs d'écran et son infobulle.
 */
export function translatePage(page: { querySelectorAll(selector: string): Iterable<Translated> }): void {
  for (const element of page.querySelectorAll('[data-i18n]')) {
    element.textContent = t(element.getAttribute('data-i18n') as Key);
  }
  for (const element of page.querySelectorAll('[data-i18n-label]')) {
    const label = t(element.getAttribute('data-i18n-label') as Key);
    element.ariaLabel = label;
    if (element.getAttribute('title') !== null) {
      element.title = label;
    }
  }
}
