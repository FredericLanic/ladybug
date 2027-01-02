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
import { describe, expect, it } from 'vitest';

import { NEW_SESSION, type Session } from '../game/session';
import { setLanguage } from '../i18n/language';
import { showCentredTexts } from './centred-texts';

setLanguage('fr');

function show(changes: Partial<Session>) {
  const elements = { countdown: { textContent: '', hidden: false }, announcement: { textContent: '', hidden: false } };
  showCentredTexts(elements, { ...NEW_SESSION, ...changes });
  return elements;
}

describe('textes au milieu du niveau', () => {
  it('écrit l’étape du départ à la place du texte d’entre deux écrans', () => {
    const { countdown, announcement } = show({ status: 'GAME_ENDING', opening: 'THREE' });

    expect(countdown.hidden).toBe(false);
    expect(countdown.textContent).toBe('3');
    expect(announcement.hidden).toBe(true);
  });

  it('se tait quand la liaison est perdue', () => {
    const { countdown, announcement } = show({ status: 'GAME_ENDING', opening: 'THREE', lost: true });

    expect(countdown.hidden).toBe(true);
    expect(announcement.hidden).toBe(true);
  });
});
