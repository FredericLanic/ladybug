import { describe, expect, it, vi } from 'vitest';

import { sampleFrame } from '../testing/sample-frame';
import { fakeContext } from '../testing/fake-canvas';
import { isDetected, lightAt, observersOf, paintVeil, type VeilContext } from './lamp';

const frame = sampleFrame('IN_GAME');

describe('mode lampe', () => {
  it('éclaire les lampes envoyées par le serveur, et elles seules', () => {
    expect(observersOf({ ...frame, lamps: [{ x: 480, y: 0 }] })).toStrictEqual([{ x: 480, y: 0 }]);
    expect(observersOf({ ...frame, lamps: [] })).toBeNull();
  });

  it('s’estompe entre le cœur du cercle et son bord', () => {
    const observers = [{ x: 0, y: 0 }];

    expect(lightAt(null, { x: 999, y: 0 })).toBe(1);
    expect(lightAt(observers, { x: 100, y: 0 })).toBe(1);
    expect(lightAt(observers, { x: 0, y: 153.6 })).toBeCloseTo(0.5);
    expect(lightAt(observers, { x: 192, y: 0 })).toBe(0);
  });

  it('ne montre un fantôme de l’ordinateur qu’à quatre cases', () => {
    expect(isDetected(null, { x: 999, y: 0 })).toBe(true);
    expect(isDetected([{ x: 0, y: 0 }], { x: 192, y: 0 })).toBe(true);
    expect(isDetected([{ x: 0, y: 0 }], { x: 193, y: 0 })).toBe(false);
  });

  it('peint le noir, puis perce un trou par observateur', () => {
    const context = fakeContext();
    const hole = vi.spyOn(context, 'arc');

    paintVeil(context as unknown as VeilContext, 100, 80, [
      { x: 10, y: 20 },
      { x: 30, y: 40 },
    ]);

    expect(context.fills).toStrictEqual([[0, 0, 100, 80]]);
    expect(context.globalCompositeOperation).toBe('destination-out');
    expect(hole).toHaveBeenNthCalledWith(1, 10, 20, 192, 0, 2 * Math.PI);
    expect(hole).toHaveBeenCalledTimes(2);
  });
});
