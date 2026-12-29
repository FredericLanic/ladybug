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
 * Un tracé écrit comme dans un fichier SVG, mesuré et parcouru en distance depuis son départ. Seules les commandes
 * absolues dont le logo se sert sont comprises : M L H V Q C Z. Le navigateur sait le faire aussi, mais pas les tests,
 * qui tournent sans page.
 */
export interface Point {
  x: number;
  y: number;
}

export interface MeasuredPath {
  length: number;
  start: Point;
  /** Le point le plus haut et le point le plus bas du tracé. */
  top: number;
  bottom: number;
  /** Le point à cette distance du départ ; avant le départ ou après l'arrivée, le bout du chemin. */
  pointAt(distance: number): Point;
  /** La distance à parcourir pour arriver au plus près de ce point. */
  distanceNearestTo(point: Point): number;
}

/** En combien de petits segments une courbe est découpée. */
const STEPS_PER_CURVE = 32;
const COMMAND = /([A-Za-z])([^A-Za-z]*)/g;
const NUMBER = /-?\d+(?:\.\d+)?/g;

const distanceBetween = (a: Point, b: Point) => Math.hypot(b.x - a.x, b.y - a.y);

const between = (a: Point, b: Point, share: number): Point => ({ x: a.x + (b.x - a.x) * share, y: a.y + (b.y - a.y) * share });

/** Le point d'une courbe de Bézier, quel que soit son nombre de points de contrôle. */
function onCurve(controls: Point[], share: number): Point {
  if (controls.length === 1) {
    return controls[0];
  }
  return onCurve(controls.slice(1).map((point, index) => between(controls[index], point, share)), share);
}

function curve(controls: Point[]): Point[] {
  return Array.from({ length: STEPS_PER_CURVE }, (_, index) => onCurve(controls, (index + 1) / STEPS_PER_CURVE));
}

function inPairs(numbers: number[]): Point[] {
  return Array.from({ length: numbers.length / 2 }, (_, index) => ({ x: numbers[2 * index], y: numbers[2 * index + 1] }));
}

/** Les points que la commande ajoute au tracé, arrivé jusqu'ici en « here ». */
function pointsOf(command: string, numbers: number[], here: Point, start: Point): Point[] {
  switch (command) {
    case 'M':
    case 'L':
      return inPairs(numbers);
    case 'H':
      return [{ x: numbers[0], y: here.y }];
    case 'V':
      return [{ x: here.x, y: numbers[0] }];
    case 'Q':
    case 'C':
      return curve([here, ...inPairs(numbers)]);
    case 'Z':
      return [start];
    default:
      throw new Error(`Commande de tracé inconnue : ${command}`);
  }
}

/** Le tracé en petits segments ; il n'a qu'un trait, sauf pour en lire le haut et le bas. */
function flatten(outline: string): Point[] {
  const points: Point[] = [];
  let start: Point = { x: 0, y: 0 };
  for (const [, command, values] of outline.matchAll(COMMAND)) {
    const added = pointsOf(command, (values.match(NUMBER) ?? []).map(Number), points.at(-1) ?? start, start);
    if (command === 'M') {
      start = added[0];
    }
    points.push(...added);
  }
  return points;
}

export function measure(outline: string): MeasuredPath {
  const points = flatten(outline);
  // la distance parcourue en arrivant à chaque point
  const walked = [0];
  points.slice(1).forEach((point, index) => walked.push(walked[index] + distanceBetween(points[index], point)));
  const heights = points.map((point) => point.y);
  return {
    length: walked[walked.length - 1],
    start: points[0],
    top: Math.min(...heights),
    bottom: Math.max(...heights),
    pointAt(distance) {
      const next = walked.findIndex((reached) => reached > distance);
      if (next === -1) {
        return points[points.length - 1];
      }
      if (next === 0) {
        return points[0];
      }
      const share = (distance - walked[next - 1]) / (walked[next] - walked[next - 1]);
      return between(points[next - 1], points[next], share);
    },
    distanceNearestTo(point) {
      const gaps = points.map((candidate) => distanceBetween(candidate, point));
      return walked[gaps.indexOf(Math.min(...gaps))];
    },
  };
}
