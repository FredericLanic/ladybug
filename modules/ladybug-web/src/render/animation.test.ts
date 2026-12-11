import { describe, expect, it } from 'vitest';

import { sampleFrame } from '../testing/sample-frame';
import { agonyStart, posesAt } from './animation';

const frame = sampleFrame('IN_GAME');
const alive = { ...frame.ladybug, status: 'NORMAL' as const };
const dying = { ...frame.ladybug, status: 'DYING' as const, agonyDuration: 1520 };

describe('animations', () => {
  it('ouvre et referme la bouche de Ladybug, une image toutes les 120 ms', () => {
    const shown = [0, 120, 240, 360, 480, 600].map((now) => posesAt(now, alive, null).ladybug);

    expect(shown).toStrictEqual(['ladybug', 'ladybugUp1', 'ladybugUp2', 'ladybugUp1', 'ladybug', 'ladybug']);
  });

  it('fait alterner la couleur et le gris des fantômes qui clignotent', () => {
    expect([0, 119, 120, 240].map((now) => posesAt(now, alive, null).flashGrey)).toStrictEqual([
      false,
      false,
      true,
      false,
    ]);
  });

  it('déroule l’agonie à partir de son début, puis efface Ladybug', () => {
    // 1520 ms : 38 battements, donc 3 battements (120 ms) par image
    const at = (elapsed: number) => posesAt(1000 + elapsed, dying, 1000).ladybug;

    expect([at(0), at(119), at(120), at(1080)]).toStrictEqual(['ladybug', 'ladybug', 'ladybugUp1', 'ladybugUp9']);
    expect(at(1200)).toBeNull();
  });

  it('retient l’heure du début de l’agonie', () => {
    const inAgony = { ...frame, ladybug: dying };

    expect(agonyStart(null, inAgony, 50)).toBe(50);
    expect(agonyStart(50, inAgony, 90)).toBe(50);
    expect(agonyStart(50, { ...frame, ladybug: alive }, 130)).toBeNull();
  });
});
