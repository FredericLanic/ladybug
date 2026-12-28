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
import { afterEach, describe, expect, it } from 'vitest';

import { setLanguage } from '../i18n/language';
import type { GameStatus } from '../protocol/messages';
import { announcement } from './announcement';

const lines = (status: GameStatus | null) => announcement(status, 4, 12500);

describe('annonce entre deux écrans', () => {
  afterEach(() => setLanguage('en'));

  it.each<[GameStatus, string[]]>([
    ['LEVEL_STARTING', ['Niveau 4']],
    ['LEVEL_ENDING', ['Prochain niveau', 'Prépare-toi']],
    ['GAME_ENDING', ['Fin du jeu', 'Fin du niveau 4']],
    ['GAME_END', ['Fin du jeu', 'Fin du niveau 4']],
    ['GAME_WINNING', ['Victoire !', 'Score 12500']],
    ['GAME_WON', ['Victoire !', 'Score 12500']],
  ])('annonce %s en français', (status, expected) => {
    setLanguage('fr');
    expect(lines(status)).toEqual(expected);
  });

  it.each<[GameStatus, string[]]>([
    ['LEVEL_STARTING', ['Level 4']],
    ['LEVEL_ENDING', ['Next level', 'Get ready']],
    ['GAME_ENDING', ['Game over', 'End of level 4']],
    ['GAME_WON', ['Victory!', 'Score 12500']],
  ])('annonce %s en anglais', (status, expected) => {
    setLanguage('en');
    expect(lines(status)).toEqual(expected);
  });

  it.each<[GameStatus | null]>([['IN_GAME'], ['PROGRAM_PRESENTATION'], [null]])('n’annonce rien pour %s', (status) => {
    expect(lines(status)).toEqual([]);
  });
});
