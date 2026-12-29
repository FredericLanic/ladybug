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
/** Pour les tests : un crayon de canvas qui retient ce qu'on lui demande, avec la couleur du moment. */
export interface Drawn {
  action: string;
  values: unknown[];
  color: string;
}

export function fakePen() {
  const drawn: Drawn[] = [];
  const pen: Record<string, unknown> = { fillStyle: '', strokeStyle: '' };
  const retain = (action: string, style: string) => {
    pen[action] = (...values: unknown[]) => {
      drawn.push({ action, values, color: String(pen[style]) });
    };
  };
  ['fill', 'fillRect', 'drawImage', 'ellipse', 'beginPath', 'save', 'restore', 'clip', 'translate', 'scale', 'rotate'].forEach((action) => retain(action, 'fillStyle'));
  ['stroke', 'setLineDash'].forEach((action) => retain(action, 'strokeStyle'));
  return { pen: pen as unknown as CanvasRenderingContext2D, drawn };
}

/** Remplace Path2D, absent hors d'un navigateur ; garde le tracé pour le reconnaître. */
export class FakePath2D {
  constructor(readonly outline: string) {}
}
