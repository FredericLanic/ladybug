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
 * Le déroulé de l'intro : ce que vaut chaque mouvement du décor à un temps donné, en millisecondes depuis le début.
 * Que des calculs, avec les durées du bureau (IntroTimeline.java).
 */

/** Ladybug tombe entre le C et le K. */
export const LADYBUG_ENTERS = 1350;
/** Elle entre dans les chemins du logo, qui commencent à bleuir. */
export const LOGO_ENTERED = 1700;
/** Elle sort du logo par le bas du K. */
export const LOGO_LEFT = 3700;
export const END = 6900;

const HALVES_MEET = 600;
const RECOIL_ENDS = 850;
const BLADE_APPEARS = 650;
const BLADE_IN_PLACE = 950;
const WORDS_APPEAR = 700;
const WORDS_MEET = 1250;
const FADE_STARTS = END - 400;

/** Assez loin pour être hors de l'écran, même très large. */
const OFF_STAGE = 1300;
const RECOIL = 16;

/** La part faite, de 0 à 1, d'un mouvement qui va de « start » à « end ». */
export function progress(time: number, start: number, end: number): number {
  return Math.min(1, Math.max(0, (time - start) / (end - start)));
}

/** Un aller-retour en douceur : 0 au début et à la fin, 1 au milieu. */
export function bump(share: number): number {
  return Math.sin(Math.PI * share);
}

function easeOut(share: number): number {
  return 1 - (1 - share) ** 3;
}

/** L'écart entre chaque moitié du logo et sa place : elles arrivent en accélérant, se cognent et reculent un peu. */
export function halvesGap(time: number): number {
  const arrival = progress(time, 0, HALVES_MEET);
  return OFF_STAGE * (1 - arrival * arrival) + RECOIL * bump(progress(time, HALVES_MEET, RECOIL_ENDS));
}

/** La taille de la pièce centrale, de 0 à 1 : elle surgit au choc des deux moitiés. */
export function bladeSize(time: number): number {
  return easeOut(progress(time, BLADE_APPEARS, BLADE_IN_PLACE));
}

/** L'écart entre chaque mot et sa place. */
export function wordsGap(time: number): number {
  return OFF_STAGE * (1 - easeOut(progress(time, WORDS_APPEAR, WORDS_MEET)));
}

/** Le noir qui couvre l'image, de 0 à 1 : il amène au menu, dont le fond est noir. */
export function darkness(time: number): number {
  return progress(time, FADE_STARTS, END);
}

export function isOver(time: number): boolean {
  return time >= END;
}
