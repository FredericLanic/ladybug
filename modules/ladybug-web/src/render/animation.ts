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
 * Quoi montrer à cette heure : la bouche de Ladybug, son agonie, le clignotement des fantômes,
 * la pulsation des portes et la vie gagnée. Les cadences sont celles du jeu de bureau. Aucune horloge ici : l'heure est donnée
 * par l'appelant.
 */
import type { Frame, Ladybug } from '../protocol/messages';
import type { LadybugPose } from './images';
import { BEAT_MS } from './motion';

/** La durée d'une image animée au bureau (TimerView.PERIOD, trois battements). */
export const POSE_MS = 3 * BEAT_MS;

/** La bouche s'ouvre et se referme (LadybugView). */
const MOUTH: LadybugPose[] = ['ladybug', 'ladybugUp1', 'ladybugUp2', 'ladybugUp1', 'ladybug'];

/** L'agonie, image par image (LadybugDyingView) ; ensuite Ladybug disparaît. */
const AGONY: LadybugPose[] = [
  'ladybug',
  'ladybugUp1',
  'ladybugUp2',
  'ladybugUp3',
  'ladybugUp4',
  'ladybugUp5',
  'ladybugUp6',
  'ladybugUp7',
  'ladybugUp8',
  'ladybugUp9',
];

/** Le bureau règle la cadence de l'agonie pour 19 images : elle finit vers la moitié. */
const AGONY_RATE = 19;

/** La pulsation d'une porte : deux fois par seconde (DoorPainter). */
const PULSE_MS = 500;

/** La durée de la vie gagnée : celle du son LADYBUG_EXTRA_PAC (1,9 s), en battements. */
const NEW_LIFE_BEATS = 48;
/** Les murs changent de teinte tous les quatre battements (CentralView). */
const GOLD_BEATS = 4;

export interface NewLife {
  /** Les murs sont dorés (phase allumée du clignotement). */
  golden: boolean;
  /** Le texte « +1 VIE » pâlit et monte d'un pixel par battement. */
  opacity: number;
  rise: number;
}

export interface Poses {
  /** La pose de chaque Ladybug visible, par nom ; null : il n'est plus visible. */
  ladybugs: Record<string, LadybugPose | null>;
  /** Un fantôme qui clignote est gris, sinon dans sa couleur. */
  flashGrey: boolean;
  /** Un Ladybug protégé est estompé, un temps sur deux. */
  blinkOff: boolean;
  /** De 0 à 1 : la pulsation des portes approchées. */
  pulse: number;
  newLife: NewLife | null;
}

/** L'heure du début de l'agonie de chaque Ladybug mourant, par nom. */
export function agonyStarts(previous: ReadonlyMap<string, number>, frame: Frame, now: number): Map<string, number> {
  return new Map(
    frame.team
      .filter((member) => member.status === 'DYING')
      .map((member): [string, number] => [member.name, previous.get(member.name) ?? now]),
  );
}

/** L'heure de la dernière vie gagnée. */
export function newLifeStart(previous: number | null, frame: Frame, now: number): number | null {
  // une vie se gagne au score commun : tous les Ladybug en jeu la reçoivent ensemble
  return frame.team.some((member) => member.newLife) ? now : previous;
}

function newLifeAt(elapsed: number): NewLife | null {
  const beats = Math.floor(elapsed / BEAT_MS);
  if (beats >= NEW_LIFE_BEATS) {
    return null;
  }
  return { golden: Math.floor(beats / GOLD_BEATS) % 2 === 0, opacity: 1 - beats / NEW_LIFE_BEATS, rise: beats };
}

function agonyImage(elapsed: number, duration: number): LadybugPose | null {
  const beatsPerImage = Math.floor(Math.floor(duration / BEAT_MS) / AGONY_RATE) + 1;
  return AGONY[Math.floor(elapsed / (beatsPerImage * BEAT_MS))] ?? null;
}

export function posesAt(
  now: number,
  ladybugs: Ladybug[],
  agonySince: ReadonlyMap<string, number>,
  newLifeSince: number | null,
): Poses {
  const step = Math.floor(now / POSE_MS);
  const poseOf = (ladybug: Ladybug) => {
    const since = agonySince.get(ladybug.name);
    return since === undefined ? MOUTH[step % MOUTH.length] : agonyImage(now - since, ladybug.agonyDuration);
  };
  return {
    ladybugs: Object.fromEntries(ladybugs.map((ladybug) => [ladybug.name, poseOf(ladybug)])),
    // le bureau commence par la couleur, puis alterne
    flashGrey: step % 2 === 1,
    blinkOff: step % 2 === 1,
    pulse: 0.5 - 0.5 * Math.cos((2 * Math.PI * now) / PULSE_MS),
    newLife: newLifeSince === null ? null : newLifeAt(now - newLifeSince),
  };
}
