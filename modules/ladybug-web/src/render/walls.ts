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
 * Le contour des murs en traits : le même contour que MazeOutline et la même table de règles que
 * WallStrokes (ladybug-presentation, en Java). Aucun dessin ici : on rend une liste de traits, en pixels du labyrinthe.
 */
import type { CellShape } from '../protocol/messages';

/** Côté d'une case, en pixels (GameMainConstants.BLOCK_SIZE). */
export const BLOCK_SIZE = 48;

export type Stroke =
  | { kind: 'line'; x1: number; y1: number; x2: number; y2: number }
  /** Un quart de cercle ; les angles sont en degrés, dans le sens des aiguilles d'une montre. */
  | { kind: 'arc'; x: number; y: number; radius: number; start: number; end: number };

type Make = (x: number, y: number) => Stroke;

const HALF = BLOCK_SIZE / 2;

/** Un trait entre deux points donnés en demi-cases à partir du coin haut-gauche de la case. */
const line =
  (x1: number, y1: number, x2: number, y2: number): Make =>
  (x, y) => ({ kind: 'line', x1: x + x1 * HALF, y1: y + y1 * HALF, x2: x + x2 * HALF, y2: y + y2 * HALF });

const arc =
  (start: number): Make =>
  (x, y) => ({ kind: 'arc', x: x + HALF, y: y + HALF, radius: HALF, start, end: start + 90 });

const STROKES = {
  leftSide: line(0, 0, 0, 2),
  upSide: line(0, 0, 2, 0),
  rightSide: line(2, 0, 2, 2),
  downSide: line(0, 2, 2, 2),
  arcLeftUp: arc(180),
  arcLeftDown: arc(90),
  arcUpRight: arc(270),
  arcRightDown: arc(0),
  leftTopHalf: line(0, 0, 0, 1),
  leftBottomHalf: line(0, 1, 0, 2),
  rightTopHalf: line(2, 0, 2, 1),
  rightBottomHalf: line(2, 1, 2, 2),
  upLeftHalf: line(0, 0, 1, 0),
  upRightHalf: line(1, 0, 2, 0),
  downLeftHalf: line(0, 2, 1, 2),
  downRightHalf: line(1, 2, 2, 2),
};

/**
 * Le contour à dessiner (MazeOutline du bureau). Les bords d'une case ne sont pas tous tracés :
 * une case voisine d'un mur perd le bord qu'elle partage avec lui, sinon ce trait droit double
 * l'arrondi du mur ; le bord extérieur du labyrinthe est dessiné à part, par les règles de place.
 */
export function outlineOf(cells: CellShape[], columns: number, rows: number): CellShape[] {
  const outline = cells.map((cell) => ({ ...cell }));
  // colonne après colonne, comme au bureau : un bord retiré n'est plus lu par les cases suivantes
  for (let column = 0; column < columns; column++) {
    for (let row = 0; row < rows; row++) {
      const index = row * columns + column;
      const cell = outline[index];
      if (cell.notAccessible) {
        if (cell.borderUp && row > 0) {
          outline[index - columns].borderDown = false;
        }
        if (cell.borderDown && row < rows - 1) {
          outline[index + columns].borderUp = false;
        }
        if (cell.borderLeft && column > 0) {
          outline[index - 1].borderRight = false;
        }
        if (cell.borderRight && column < columns - 1) {
          outline[index + 1].borderLeft = false;
        }
      }
      if (column === 0) {
        cell.borderLeft = false;
      } else if (column === columns - 1) {
        cell.borderRight = false;
      }
      if (row === 0) {
        cell.borderUp = false;
      } else if (row === rows - 1) {
        cell.borderDown = false;
      }
    }
  }
  return outline;
}

/** La configuration d'une case : ses bordures, sa place et ses voisines. */
function spotOf(cells: CellShape[], columns: number, rows: number, column: number, row: number) {
  const cell = cells[row * columns + column];
  return {
    column,
    row,
    left: cell.borderLeft,
    up: cell.borderUp,
    right: cell.borderRight,
    down: cell.borderDown,
    hasWest: column > 0,
    hasEast: column < columns - 1,
    hasNorth: row > 0,
    hasSouth: row < rows - 1,
    /** Première colonne, dernière colonne, première et dernière rangée. */
    first: column === 0,
    last: column === columns - 1,
    top: row === 0,
    bottom: row === rows - 1,
    /** La voisine décalée ; à n'appeler qu'après avoir vérifié qu'elle existe. */
    at: (dColumn: number, dRow: number) => cells[(row + dRow) * columns + column + dColumn],
  };
}

type Spot = ReturnType<typeof spotOf>;
type Rule = [(s: Spot) => boolean, keyof typeof STROKES];

/** L'ordre est celui de WallStrokes : un trait dessiné deux fois n'a pas la même teinte. */
const RULES: Rule[] = [
  [(s) => (s.left && !s.up && !s.down) || (s.first && !s.top && !s.bottom), 'leftSide'],
  [(s) => (s.up && !s.left && !s.right) || (s.top && !s.first && !s.last), 'upSide'],
  [(s) => (s.right && !s.up && !s.down) || (s.last && !s.top && !s.bottom), 'rightSide'],
  [(s) => (s.down && !s.left && !s.right) || (s.bottom && !s.first && !s.last), 'downSide'],
  [(s) => (s.left && s.up) || (s.first && s.top), 'arcLeftUp'],
  [(s) => (s.left && s.top) || (s.first && s.bottom), 'leftTopHalf'],
  [(s) => (s.right && s.top) || (s.last && s.bottom), 'rightTopHalf'],
  [(s) => (s.right && s.bottom) || (s.last && s.top), 'rightBottomHalf'],
  [(s) => (s.left && s.bottom) || (s.first && s.top), 'leftBottomHalf'],
  [(s) => (s.up && s.first) || (s.last && s.top), 'upLeftHalf'],
  [(s) => (s.down && s.first) || (s.last && s.bottom), 'downLeftHalf'],
  [(s) => (s.up && s.last) || (s.first && s.top), 'upRightHalf'],
  [(s) => (s.down && s.last) || (s.first && s.bottom), 'downRightHalf'],
  [(s) => (s.left && s.down) || (s.first && s.bottom), 'arcLeftDown'],
  [(s) => (s.right && s.up) || (s.last && s.top), 'arcUpRight'],
  [(s) => (s.right && s.down) || (s.last && s.bottom), 'arcRightDown'],
  // prolongements vers la voisine de droite
  [(s) => s.left && s.up && s.hasEast && s.at(1, 0).borderUp, 'upRightHalf'],
  [(s) => s.up && s.hasEast && s.row > 1 && s.at(1, -1).borderLeft, 'upRightHalf'],
  [(s) => s.left && s.down && s.hasEast && s.at(1, 0).borderDown, 'downRightHalf'],
  [(s) => s.down && s.hasEast && s.hasSouth && s.at(1, 1).borderLeft, 'downRightHalf'],
  // vers la voisine de gauche
  [(s) => s.right && s.up && s.hasWest && s.at(-1, 0).borderUp, 'upLeftHalf'],
  [(s) => s.up && s.hasWest && s.row > 1 && s.at(-1, -1).borderRight, 'upLeftHalf'],
  [(s) => s.right && s.down && s.hasWest && (s.at(-1, 0).borderDown || s.at(-1, 0).borderRight), 'downLeftHalf'],
  [(s) => s.down && s.hasWest && s.hasSouth && (s.at(-1, 0).borderDown || s.at(-1, 1).borderRight), 'downLeftHalf'],
  // vers la voisine du dessous
  [(s) => s.right && s.up && s.hasSouth && s.at(0, 1).borderRight, 'rightBottomHalf'],
  [(s) => s.right && s.hasSouth && s.hasEast && s.at(1, 1).borderUp, 'rightBottomHalf'],
  [(s) => s.left && s.up && s.hasSouth && s.at(0, 1).borderLeft, 'leftBottomHalf'],
  [(s) => s.left && s.hasSouth && s.hasWest && s.at(-1, 1).borderUp, 'leftBottomHalf'],
  // vers la voisine du dessus
  [(s) => s.right && s.down && s.hasNorth && s.at(0, -1).borderRight, 'rightTopHalf'],
  [(s) => s.right && s.hasNorth && s.hasEast && s.at(1, -1).borderDown, 'rightTopHalf'],
  [(s) => s.left && s.down && s.hasNorth && s.at(0, -1).borderLeft, 'leftTopHalf'],
  [(s) => s.left && s.hasNorth && s.hasWest && s.at(-1, -1).borderDown, 'leftTopHalf'],
];

/** Tous les traits du labyrinthe, case après case ; les cases sont rangées ligne par ligne. */
export function wallStrokes(cells: CellShape[], columns: number, rows: number): Stroke[] {
  const strokes: Stroke[] = [];
  const outline = outlineOf(cells, columns, rows);
  for (let row = 0; row < rows; row++) {
    for (let column = 0; column < columns; column++) {
      const spot = spotOf(outline, columns, rows, column, row);
      for (const [applies, stroke] of RULES) {
        if (applies(spot)) {
          strokes.push(STROKES[stroke](column * BLOCK_SIZE, row * BLOCK_SIZE));
        }
      }
    }
  }
  return strokes;
}
