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
/**
 * La poursuite du menu est dessinée par le CSS (index.html) ; ici, seul le hasard : l'écart entre
 * les fantômes, changé à chaque traversée, et la petite avance ou le petit retard de chacun, qui le
 * fait accélérer et ralentir.
 */

/** Ce qui peut s'ajouter, en pixels, à l'écart normal entre deux fantômes. */
export const MAX_DELTA = 31;

/*
 * Les octets tirés sont découpés par un masque de bits et non par un reste de division, qui
 * favoriserait certaines valeurs : les étendues sont donc des puissances de deux (32 et 16).
 */

/** Le retard le plus grand d'un personnage sur sa place, en pixels ; son avance, un pixel de moins. */
export const MAX_DRIFT = 8;

/** Le temps pour passer d'un décalage au suivant ; la transition du CSS (index.html) dure autant. */
export const DRIFT_MS = 1000;

export type ChaseRun = Pick<HTMLElement, 'querySelectorAll' | 'addEventListener'>;

/** Des octets au hasard, un par écart à tirer. */
type Draw = (count: number) => Uint8Array;

const randomBytes: Draw = (count) => crypto.getRandomValues(new Uint8Array(count));

/** @param run une file : ses fantômes, puis Ladybug */
export function startChase(run: ChaseRun, draw: Draw = randomBytes): void {
  const spread = () => {
    // le premier reste en tête de file, chacun des suivants prend son écart
    const followers = Array.from(run.querySelectorAll<HTMLElement>('.ghost')).slice(1);
    const draws = draw(followers.length);
    followers.forEach((ghost, index) => {
      ghost.style.marginLeft = `${draws[index] & MAX_DELTA}px`;
    });
  };
  const drift = () => {
    // Ladybug aussi ; « left » et non une marge : chacun bouge sans déplacer les suivants
    const characters = Array.from(run.querySelectorAll<HTMLElement>('.ghost, .lady'));
    const draws = draw(characters.length);
    characters.forEach((character, index) => {
      character.style.left = `${(draws[index] & (2 * MAX_DRIFT - 1)) - MAX_DRIFT}px`;
    });
  };
  spread();
  drift();
  setInterval(drift, DRIFT_MS);
  run.addEventListener('animationiteration', (event) => {
    // l'ondulation des fantômes et la bouche remontent aussi ici ; seule la file, hors champ à ce
    // moment, peut changer ses écarts sans que cela se voie
    if (event.target === (run as unknown)) {
      spread();
    }
  });
}
