/**
 * Les portes en rendu en traits (DoorPainter) : un pointillé violet sur les deux faces, qui
 * pulse quand un personnage qui sait l'ouvrir s'approche. Aucun dessin ici : on rend les traits.
 */
import type { CellShape, Door } from '../protocol/messages';
import { BLOCK_SIZE } from './walls';

/** Un trait de (x1, y1) à (x2, y2), en pixels du labyrinthe. */
export type Segment = [x1: number, y1: number, x2: number, y2: number];

export interface DoorFace {
  /** Le trait du mur à effacer avant de pointiller, null pour le garder dessous. */
  erase: Segment | null;
  dashes: Segment[];
  alpha: number;
}

const DASH = 6;
const GAP = 5;
/** Retrait aux deux bouts de la face, pour ne pas toucher les coins arrondis. */
const INSET = 4;
/** Ouverture à partir de laquelle la porte laisse passer : ce n'est plus un mur. */
const PASSABLE_FROM = 0.5;
/** Opacité des lignes au repos et au plus fort de la pulsation (sur 255). */
const LINE_ALPHA = 190;
const BLINK_ALPHA = 255;

function dashesOf(x: number, y: number, vertical: boolean): Segment[] {
  const dashes: Segment[] = [];
  for (let from = INSET; from < BLOCK_SIZE - INSET; from += DASH + GAP) {
    const to = Math.min(from + DASH, BLOCK_SIZE - INSET);
    dashes.push(vertical ? [x, y + from, x, y + to] : [x + from, y, x + to, y]);
  }
  return dashes;
}

/**
 * @param cells les cases à l'écran : une case cachée y est un mur, sa face n'est donc pas dessinée
 * @param pulse de 0 (au repos) à 1 (le plus marqué)
 */
export function doorFaces(cells: CellShape[], columns: number, rows: number, doors: Door[], pulse: number): DoorFace[] {
  const free = (column: number, row: number) =>
    column >= 0 && column < columns && row >= 0 && row < rows && !cells[row * columns + column].notAccessible;
  return doors
    .filter((door) => door.openness < PASSABLE_FROM)
    .flatMap((door) => {
      const { x, y } = door.cell;
      // Le bureau regarde le vrai labyrinthe (« gauche et droite libres »). Ici une case cachée
      // ressemble à un mur : le passage va dans le sens où il y a le plus de voisines libres.
      const sideways = Number(free(x - 1, y)) + Number(free(x + 1, y)) > Number(free(x, y - 1)) + Number(free(x, y + 1));
      const blink = door.approached ? pulse : 0;
      const alpha = ((LINE_ALPHA + (BLINK_ALPHA - LINE_ALPHA) * blink) * (1 - door.openness)) / 255;
      const neighbours = sideways
        ? [free(x - 1, y), free(x + 1, y)]
        : [free(x, y - 1), free(x, y + 1)];
      return neighbours.flatMap((shown, side) => {
        if (!shown) {
          return [];
        }
        const left = x * BLOCK_SIZE + (sideways ? side * BLOCK_SIZE : 0);
        const top = y * BLOCK_SIZE + (sideways ? 0 : side * BLOCK_SIZE);
        const face: Segment = sideways
          ? [left, top + INSET, left, top + BLOCK_SIZE - INSET]
          : [left + INSET, top, left + BLOCK_SIZE - INSET, top];
        // comme au bureau, le trait plein n'est effacé que sur la face de droite ou du bas
        return [{ erase: side === 1 ? face : null, dashes: dashesOf(left, top, sideways), alpha }];
      });
    });
}
