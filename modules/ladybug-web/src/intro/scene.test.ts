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
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { type Drawn, FakePath2D, fakePen } from '../testing/fake-pen';
import { INK } from './logo';
import { createScene } from './scene';
import { END } from './timeline';

const BLUES = ['#DBE7FF', '#BCD3FF', '#9DC0FF', '#7EAAFF', '#5D94FF', '#3D7EFF'];

function scene({ ratio = 1, picture = { complete: true, naturalWidth: 45 } } = {}) {
  const canvas = { width: 0, height: 0, clientWidth: 1000, clientHeight: 735 };
  const { pen, drawn } = fakePen();
  const load = vi.fn((name: string) => ({ ...picture, name }));
  const draw = createScene(canvas, pen, () => ratio, load);
  const at = (time: number): Drawn[] => {
    drawn.length = 0;
    draw(time);
    return [...drawn];
  };
  return { canvas, load, at };
}

const actions = (drawn: Drawn[], action: string) => drawn.filter((one) => one.action === action);

describe('dessin de l’intro', () => {
  beforeEach(() => {
    vi.stubGlobal('Path2D', FakePath2D);
  });
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('commence sur du blanc, sans bleu ni Ladybug', () => {
    const drawn = scene().at(0);

    expect(actions(drawn, 'fillRect')[0]).toStrictEqual({ action: 'fillRect', values: [0, 0, 1000, 735], color: '#fff' });
    expect(actions(drawn, 'stroke')).toHaveLength(0);
    expect(actions(drawn, 'drawImage')).toHaveLength(0);
  });

  it('dessine le bleu, puis le logo par-dessus, puis Ladybug', () => {
    const order = scene()
      .at(3000)
      .filter(({ action, color }) => action === 'stroke' || action === 'drawImage' || (action === 'fill' && color === INK))
      .map(({ action }) => action);

    expect(order.lastIndexOf('stroke')).toBeLessThan(order.indexOf('fill'));
    expect(order.lastIndexOf('fill')).toBeLessThan(order.indexOf('drawImage'));
    // le C, le K, la pièce centrale et onze lettres, avec leurs trous
    expect(order.filter((action) => action === 'fill')).toHaveLength(14);
  });

  it('perce le rond des lettres', () => {
    expect(actions(scene().at(0), 'fill').every(({ values }) => values[1] === 'evenodd')).toBe(true);
  });

  it('bleuit les chemins peu à peu, du plus pâle au plus foncé', () => {
    const { at } = scene();
    const shades = (time: number) => [...new Set(actions(at(time), 'stroke').map(({ color }) => color))];

    expect(shades(1720)).toStrictEqual(BLUES.slice(0, 1));
    expect(shades(3700)).toStrictEqual(BLUES);
  });

  it('a tout bleui avant que Ladybug finisse ses rebonds', () => {
    const darkest = actions(scene().at(5000), 'setLineDash').filter(({ color }) => color === BLUES[5]);

    expect(darkest).toHaveLength(5);
    // le tiret couvre le chemin entier : il est plus long que le vide, moins la largeur du trait
    darkest.forEach(({ values }) => {
      const [shown, hidden] = values[0] as [number, number];
      expect(shown).toBeGreaterThan(hidden - 58);
    });
  });

  it('enfonce la lettre où Ladybug retombe, et elle seule', () => {
    const shifts = actions(scene().at(4230), 'translate').map(({ values }) => values[1]);

    expect(shifts.filter((shift) => Math.abs(Number(shift) - 13) < 0.1)).toHaveLength(1);
  });

  it('entoure Ladybug d’un liseré blanc et la pose au bon endroit', () => {
    const drawn = scene().at(6400);
    const [halo] = actions(drawn, 'ellipse');
    const [ladybug] = actions(drawn, 'drawImage');

    expect(halo).toMatchObject({ color: '#fff', values: [559, 743.5, 17, 17, 0, 0, 2 * Math.PI] });
    expect(ladybug.values).toStrictEqual([expect.objectContaining({ name: 'blue/ladybug-right' }), 545, 729.5, 28, 28]);
  });

  it('charge ses images d’avance', () => {
    const { load } = scene();

    expect(load).toHaveBeenCalledWith('blue/ladybugUp2-left');
    expect(new Set(load.mock.calls.map(([name]) => name)).size).toBe(12);
  });

  it.each([
    ['pas encore reçue', { complete: false, naturalWidth: 0 }],
    ['perdue', { complete: true, naturalWidth: 0 }],
  ])('continue sans Ladybug si son image est %s', (_, picture) => {
    const drawn = scene({ picture }).at(3000);

    expect(actions(drawn, 'drawImage')).toHaveLength(0);
    expect(actions(drawn, 'ellipse')).toHaveLength(0);
    expect(actions(drawn, 'stroke').length).toBeGreaterThan(0);
  });

  it('finit au noir', () => {
    expect(actions(scene().at(END), 'fillRect').at(-1)?.color).toBe('rgba(0, 0, 0, 1)');
  });

  it('suit la taille de l’écran, en limitant les pixels d’un téléphone', () => {
    const { canvas, at } = scene({ ratio: 3 });
    at(0);
    expect(canvas).toMatchObject({ width: 2000, height: 1470 });

    Object.assign(canvas, { clientWidth: 400, clientHeight: 800 });
    at(16);
    expect(canvas).toMatchObject({ width: 800, height: 1600 });
  });
});
