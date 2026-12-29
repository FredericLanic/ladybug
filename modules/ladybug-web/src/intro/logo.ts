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
 * Le logo du studio C'hoari Kylo : le C, le K, la pièce centrale qui les relie et le nom dessous. Les mêmes tracés
 * qu'au bureau (StudioLogo.java).
 */
import { LETTERS, type LetterName, pressing } from './letters';
import { pressAt } from './run';
import { bladeSize, halvesGap, wordsGap } from './timeline';

export const INK = '#12181C';

const LEFT_HALF = `
  M564 207 H440 C308.3 207 201.5 313.8 201.5 445.5 C201.5 577.2 308.3 684 440 684 H564 V558 H512 V632 H440
  C337 632 253.5 548.5 253.5 445.5 C253.5 342.5 337 259 440 259 H512 V333 H564 Z
  M491 280 H440 C348.6 280 274.5 354.1 274.5 445.5 C274.5 536.9 348.6 611 440 611 H491 V558 H440
  C377.9 558 327.5 507.6 327.5 445.5 C327.5 383.4 377.9 333 440 333 H491 Z`;
const BLADE = `
  M437 367 H464 C490 378 508 394 508 411 C508 423 500 429.5 488 429.5 C466 428 450 440 437 459 Z`;
const RIGHT_HALF = `
  M512 367 C527 367 540 369 551.5 375 L670 207 H823 L656 445 L823 684 H670 L552 515
  C541 521 530 523.5 519 523.5 H437.5 C445 500 458 460 481 460 C490 460 497 464 503 474
  C515 489 530 497.5 549 497.5 C566 497.5 580 490 590.5 480.5 L697 632 H722 L592 445 L722 259 H697
  L566.5 445 L577.5 461.5 C570 468 561 471 551 471 C536 471 527 461 527 450 C527 438 536 436 536 415
  C536 395 525 378 512 367 Z`;
/** Le point autour duquel la pièce centrale tourne en surgissant : le creux du K. */
const BLADE_PIVOT = { x: 530, y: 445 };

/** Prépare le logo ; le résultat le dessine à un instant donné. */
export function createLogo(): (pen: CanvasRenderingContext2D, time: number) => void {
  const leftHalf = new Path2D(LEFT_HALF);
  const rightHalf = new Path2D(RIGHT_HALF);
  const blade = new Path2D(BLADE);
  const letters = (Object.keys(LETTERS) as LetterName[]).map((name) => ({
    name,
    side: LETTERS[name].side,
    shape: new Path2D(LETTERS[name].outline),
  }));

  /** Remplit la forme dans un repère à elle ; un contour dans un autre y fait un trou (le rond du « o »). */
  const fill = (pen: CanvasRenderingContext2D, shape: Path2D, place: () => void) => {
    pen.save();
    place();
    pen.fill(shape, 'evenodd');
    pen.restore();
  };

  /** La pièce centrale fait un demi-tour en grandissant. */
  const drawBlade = (pen: CanvasRenderingContext2D, size: number) =>
    fill(pen, blade, () => {
      pen.translate(BLADE_PIVOT.x, BLADE_PIVOT.y);
      pen.rotate(-Math.PI * (1 - size));
      pen.scale(size, size);
      pen.translate(-BLADE_PIVOT.x, -BLADE_PIVOT.y);
    });

  const drawLetters = (pen: CanvasRenderingContext2D, time: number) => {
    const gap = wordsGap(time);
    const press = pressAt(time);
    for (const { name, side, shape } of letters) {
      const { scale, shift } = pressing(name, press?.letter === name ? press.weight : 0);
      fill(pen, shape, () => {
        pen.translate(side === 'left' ? -gap : gap, shift);
        pen.scale(1, scale);
      });
    }
  };

  return (pen, time) => {
    const gap = halvesGap(time);
    pen.fillStyle = INK;
    fill(pen, leftHalf, () => pen.translate(-gap, 0));
    fill(pen, rightHalf, () => pen.translate(gap, 0));
    drawBlade(pen, bladeSize(time));
    drawLetters(pen, time);
  };
}
