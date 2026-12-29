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
 * Le bleu qui gagne les chemins du logo derrière Ladybug : très pâle près d'elle, il fonce avec la distance. Aux
 * croisements, il part aussi de lui-même dans les chemins qu'elle ne prend pas. Les mêmes tracés et les mêmes
 * nuances qu'au bureau (BlueTrail.java).
 *
 * La traînée est plus large que les chemins : le logo, dessiné par-dessus, en cache les bords.
 */
import { type MeasuredPath, measure } from './path';
import { ROAD, ROAD_OUTLINE } from './run';

/** Une nuance, et la distance derrière la tête de la traînée où elle commence ; de la plus pâle à la plus foncée. */
const SHADES = [
  { delay: 0, color: '#DBE7FF' },
  { delay: 50, color: '#BCD3FF' },
  { delay: 110, color: '#9DC0FF' },
  { delay: 180, color: '#7EAAFF' },
  { delay: 260, color: '#5D94FF' },
  { delay: 350, color: '#3D7EFF' },
];

const SIDE_LANES = [
  // le bas de l'ouverture du C
  'M501.5 541 H564',
  // le tour de l'intérieur du C, puis la courbe du haut de la pièce centrale
  `M440 541 C388.4 541 346.5 499.1 346.5 447.5 C346.5 395.9 388.4 354 440 354 H478
  C505 356 523 385 523 412 C523 432 512 436 514 455`,
  // le milieu du C
  `M428 488 Q424 500 415 493 C388.5 493 367 471.5 367 445 C367 418.5 388.5 397 415 397
  Q416 400 414 410 V470 L396 478`,
  // le bras du haut du K
  'M584 472 L579 446 L714 252',
];

/** Là où le bleu a le droit d'aller : il ne déborde pas par les ouvertures du logo. */
const INSIDE_THE_LOGO = `
  M200 255 H564 V636 H200 Z M564 411 L690 255 H735 V636 H690 L564 532 Z`;
const WIDTH = 58;

/** Un chemin à bleuir, et la distance que Ladybug doit parcourir avant qu'il commence. */
interface Lane {
  shape: Path2D;
  length: number;
  delay: number;
}

function lane(outline: string, delayOf: (path: MeasuredPath) => number): Lane {
  const path = measure(outline);
  return { shape: new Path2D(outline), length: path.length, delay: delayOf(path) };
}

/** Trace le début du chemin, sur cette longueur : un seul tiret, suivi d'un vide plus long que le chemin. */
function drawBeginning(pen: CanvasRenderingContext2D, { shape, length }: Lane, shown: number): void {
  pen.setLineDash([shown, length + WIDTH]);
  pen.stroke(shape);
}

/** Prépare les chemins ; le résultat les bleuit, selon le chemin déjà parcouru par Ladybug dans le logo. */
export function createTrail(): (pen: CanvasRenderingContext2D, distance: number) => void {
  const inside = new Path2D(INSIDE_THE_LOGO);
  const lanes = [
    lane(ROAD_OUTLINE, () => 0),
    ...SIDE_LANES.map((outline) => lane(outline, (path) => ROAD.distanceNearestTo(path.start))),
  ];

  return (pen, distance) => {
    pen.save();
    pen.clip(inside);
    pen.lineWidth = WIDTH;
    pen.lineCap = 'butt';
    pen.lineJoin = 'round';
    // nuance par nuance : une plus pâle ne recouvre jamais une plus foncée
    for (const { delay, color } of SHADES) {
      pen.strokeStyle = color;
      for (const each of lanes) {
        const shown = distance - each.delay - delay;
        if (shown > 0) {
          drawBeginning(pen, each, shown);
        }
      }
    }
    pen.restore();
  };
}
