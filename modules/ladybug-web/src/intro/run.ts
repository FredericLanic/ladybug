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
 * Le parcours de Ladybug dans l'intro : elle tombe entre le C et le K, suit les chemins du logo, puis rebondit de
 * lettre en lettre jusqu'au « i », dont elle devient le point. Le même qu'au bureau (LadybugRun.java).
 */
import type { Side } from '../render/images';
import { type LetterName, pressing, topOf } from './letters';
import { type MeasuredPath, measure, type Point } from './path';
import { bump, LADYBUG_ENTERS, LOGO_ENTERED, LOGO_LEFT, progress } from './timeline';

/** La route de Ladybug dans le logo, du haut du C au bas du K. */
export const ROAD_OUTLINE = `
  M566 350 H515 Q501.5 350 501.5 336 V283 Q501.5 269.5 488 269.5 H440
  C342.8 269.5 264 348.3 264 445.5 C264 542.7 342.8 621.5 440 621.5 H488
  Q501.5 621.5 501.5 608 V555 Q501.5 541 487 541 H440 Q418 541 422 515
  C428 480 450 444 480 444 C500 444 508 456 518 468 C534 488 560 490 584 472
  L594 468 L714 639`;
export const ROAD = measure(ROAD_OUTLINE);
const FALL = measure('M610 60 L573 335 Q571 350 566 350');

/** Dans les chemins, elle doit tenir entre les murs. */
const RADIUS_IN_LOGO = 8.5;
const RADIUS_ON_LETTERS = 14;
/** Sa distance devant et derrière elle qui donne la direction du chemin. */
const LOOK_AHEAD = 3;

const MOUTH_CLOSED = 0;
const MOUTH_FRAMES = 4;
const MOUTH_FRAME_DURATION = 60;
/** Sur le « i », elle croque encore un peu, puis ferme la bouche : le point est rond. */
const MOUTH_CLOSES = 6300;

/** Où est Ladybug, et comment. */
export interface Pose extends Point {
  radius: number;
  heading: Side;
  /** L'image de la bouche, de 0 (fermée) à 3. */
  mouth: number;
  /** De 0 (ronde) à 1 (la plus tassée, en retombant). */
  flattening: number;
}

/** Une lettre que Ladybug enfonce, et son poids dessus, de 0 à 1. */
export interface Press {
  letter: LetterName;
  weight: number;
}

/** Une lettre où Ladybug retombe : où, quand, combien de temps elle y reste, et la hauteur du saut qui l'y amène. */
interface Landing extends Point {
  letter: LetterName;
  time: number;
  leaves: number;
  jump: number;
}

function landing(letter: LetterName, x: number, time: number, rest: number, jump: number): Landing {
  return { letter, x, y: topOf(letter) - RADIUS_ON_LETTERS, time, leaves: time + rest, jump };
}

const LANDINGS = [
  landing('l', 744.5, 4180, 100, 95),
  landing('k', 610.5, 4680, 100, 80),
  landing('i', 559, 5160, 240, 80),
  landing('i', 559, 5730, 120, 70),
];

const between = (from: number, to: number, share: number) => from + (to - from) * share;

const chompingMouth = (time: number) => Math.floor(time / MOUTH_FRAME_DURATION) % MOUTH_FRAMES;

/** Celle des quatre directions du jeu qui est la plus proche du mouvement. */
function mainDirection(dx: number, dy: number): Side {
  if (Math.abs(dx) >= Math.abs(dy)) {
    return dx < 0 ? 'left' : 'right';
  }
  return dy < 0 ? 'up' : 'down';
}

/** La distance parcourue dans le logo ; elle continue de grandir après la sortie, pour finir de bleuir les chemins. */
export function distanceInLogo(time: number): number {
  return Math.max(0, ((time - LOGO_ENTERED) / (LOGO_LEFT - LOGO_ENTERED)) * ROAD.length);
}

/** La lettre que Ladybug enfonce à cet instant, s'il y en a une. */
export function pressAt(time: number): Press | undefined {
  const pressed = LANDINGS.find((candidate) => candidate.time <= time && time < candidate.leaves);
  return pressed && { letter: pressed.letter, weight: bump(progress(time, pressed.time, pressed.leaves)) };
}

function along(path: MeasuredPath, distance: number, time: number): Pose {
  const behind = path.pointAt(distance - LOOK_AHEAD);
  const ahead = path.pointAt(distance + LOOK_AHEAD);
  return {
    ...path.pointAt(distance),
    radius: RADIUS_IN_LOGO,
    heading: mainDirection(ahead.x - behind.x, ahead.y - behind.y),
    mouth: chompingMouth(time),
    flattening: 0,
  };
}

/** D'où part le saut vers cette lettre : la sortie du logo pour la première, la lettre d'avant ensuite. */
function takeOffTo(next: Landing): Point & { radius: number; time: number } {
  const previous = LANDINGS[LANDINGS.indexOf(next) - 1];
  return previous === undefined
    ? { ...ROAD.pointAt(ROAD.length), radius: RADIUS_IN_LOGO, time: LOGO_LEFT }
    : { x: previous.x, y: previous.y, radius: RADIUS_ON_LETTERS, time: previous.leaves };
}

function jumpingTo(next: Landing, time: number): Pose {
  const from = takeOffTo(next);
  const share = progress(time, from.time, next.time);
  const height = next.jump * 4 * share * (1 - share);
  return {
    x: between(from.x, next.x, share),
    y: between(from.y, next.y, share) - height,
    radius: between(from.radius, RADIUS_ON_LETTERS, share),
    heading: mainDirection(next.x - from.x, 0),
    mouth: chompingMouth(time),
    flattening: 0,
  };
}

/** Posée sur la dernière lettre touchée, qu'elle enfonce ou non. */
function standingOn(touched: Landing, time: number): Pose {
  const weight = pressAt(time)?.weight ?? 0;
  const { scale, shift } = pressing(touched.letter, weight);
  return {
    x: touched.x,
    y: topOf(touched.letter) * scale + shift - RADIUS_ON_LETTERS,
    radius: RADIUS_ON_LETTERS,
    heading: 'right',
    mouth: time < MOUTH_CLOSES ? chompingMouth(time) : MOUTH_CLOSED,
    flattening: weight,
  };
}

function onLetters(time: number): Pose {
  const next = LANDINGS.find((candidate) => time < candidate.time);
  if (next !== undefined && pressAt(time) === undefined) {
    return jumpingTo(next, time);
  }
  const touched = LANDINGS.findLast((candidate) => candidate.time <= time) ?? LANDINGS[0];
  return standingOn(touched, time);
}

/** Où est Ladybug, et comment ; rien tant qu'elle n'est pas entrée en scène. */
export function poseAt(time: number): Pose | undefined {
  if (time < LADYBUG_ENTERS) {
    return undefined;
  }
  if (time < LOGO_ENTERED) {
    return along(FALL, progress(time, LADYBUG_ENTERS, LOGO_ENTERED) * FALL.length, time);
  }
  if (time < LOGO_LEFT) {
    return along(ROAD, distanceInLogo(time), time);
  }
  return onLetters(time);
}
