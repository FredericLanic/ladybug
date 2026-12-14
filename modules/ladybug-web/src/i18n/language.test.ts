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
import { describe, expect, it, vi } from 'vitest';

import page from '../../index.html?raw';
import { fakeTarget } from '../testing/fake-target';
import { EN, FR } from './dictionary';
import { detectLanguage, onLanguageChange, setLanguage, startLanguage, t, translatePage } from './language';

function element(attributes: Record<string, string>) {
  return { textContent: '', title: '', ariaLabel: '', getAttribute: (name: string) => attributes[name] ?? null };
}

type Select = Parameters<typeof startLanguage>[0];
const fakeSelect = () => ({ ...fakeTarget(), value: '' });

describe('langue', () => {
  it('suit le choix retenu, puis le navigateur, puis l’anglais', () => {
    expect(detectLanguage('fr', 'de-DE')).toBe('fr');
    expect(detectLanguage('en', 'fr-FR')).toBe('en');
    expect(detectLanguage(null, 'fr-CA')).toBe('fr');
    expect(detectLanguage('xx', 'de-DE')).toBe('en');
    expect(detectLanguage(null, undefined)).toBe('en');
  });

  it('écrit les textes dans la langue courante', () => {
    setLanguage('en');
    expect(t('lifeCount', 3)).toBe('3 lives');
    setLanguage('fr');
    expect(t('lifeCount', 3)).toBe('3 vies');
    expect(t('countdown')).toBe('Prêt ?');
  });

  it('retient le choix des Paramètres et prévient la page', () => {
    const select = fakeSelect();
    const stored = new Map<string, string>();
    const storage = () =>
      ({ getItem: (key: string) => stored.get(key) ?? null, setItem: (key: string, value: string) => stored.set(key, value) }) as unknown as Storage;
    const changed = vi.fn();
    onLanguageChange(changed);

    startLanguage(select as unknown as Select, storage, 'fr-FR');
    expect(select.value).toBe('fr');
    select.value = 'en';
    select.emit('change');

    expect(t('yes')).toBe('Yes');
    expect(stored.get('ladybug.language')).toBe('en');
    expect(changed).toHaveBeenCalledTimes(2);
  });

  it('marche quand le stockage est interdit', () => {
    const select = fakeSelect();
    const storage = (): Storage => {
      throw new Error('interdit');
    };

    startLanguage(select as unknown as Select, storage, 'en-US');
    select.value = 'fr';
    select.emit('change');

    expect(t('no')).toBe('Non');
  });

  it('traduit les textes fixes, les noms et les infobulles', () => {
    setLanguage('fr');
    const text = element({ 'data-i18n': 'join' });
    const button = element({ 'data-i18n-label': 'copyCode', title: '' });
    const image = element({ 'data-i18n-label': 'ready' });

    translatePage({
      querySelectorAll: (selector) => (selector === '[data-i18n]' ? [text] : [button, image]),
    });

    expect(text.textContent).toBe('Rejoindre');
    expect(button.ariaLabel).toBe('Copier le code');
    expect(button.title).toBe('Copier le code');
    expect(image.title).toBe('');
  });

  it('connaît toutes les clés de la page, et les écrit dans les deux langues', () => {
    const keys = [...page.matchAll(/data-i18n(?:-label)?="([^"]+)"/g)].map((match) => match[1]);

    expect(keys.length).toBeGreaterThan(25);
    expect(keys.filter((key) => !(key in EN))).toStrictEqual([]);
    expect(Object.keys(FR).sort()).toStrictEqual(Object.keys(EN).sort());
  });
});
