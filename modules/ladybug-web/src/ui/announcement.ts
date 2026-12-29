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
/** Ce que la page annonce au milieu du niveau, entre deux écrans, comme le bureau. */
import { t } from '../i18n/language';
import type { GameStatus, OpeningStep } from '../protocol/messages';

type Lines = (numLevel: number, score: number) => string[];

const levelStart: Lines = (numLevel) => [`${t('level')} ${numLevel}`];
const levelEnd: Lines = () => [t('nextLevel'), t('getReady')];
const gameOver: Lines = (numLevel) => [t('gameOver'), t('endOfLevel', numLevel)];
const victory: Lines = (_, score) => [t('victory'), `${t('score')} ${score}`];

/** Les écrans annoncés ; le bureau les dessine dans GameScreens. */
const ANNOUNCED: Partial<Record<GameStatus, Lines>> = {
  LEVEL_STARTING: levelStart,
  LEVEL_ENDING: levelEnd,
  GAME_ENDING: gameOver,
  GAME_END: gameOver,
  GAME_WINNING: victory,
  GAME_WON: victory,
};

/** Les lignes à écrire pour cet écran ; aucune en pleine partie ou hors partie. */
export function announcement(status: GameStatus | null, numLevel: number, score: number): string[] {
  return status === null ? [] : (ANNOUNCED[status]?.(numLevel, score) ?? []);
}

/** Ce qui s'écrit à cette étape du départ d'une partie ; vide hors du départ. */
export function openingText(step: OpeningStep, numLevel: number): string {
  const texts: Record<OpeningStep, string> = {
    LEVEL: `${t('level')} ${numLevel}`,
    READY: t('countdown'),
    THREE: '3',
    TWO: '2',
    ONE: '1',
    NONE: '',
  };
  return texts[step];
}
