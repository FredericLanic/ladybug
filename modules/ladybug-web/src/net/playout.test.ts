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
import { describe, expect, it, vi } from 'vitest';

import type { Frame, Layout } from '../protocol/messages';
import { BEAT_MS } from '../render/motion';
import { sampleFrame } from '../testing/sample-frame';
import { createPlayout, immediatePacer, MAX_DEPTH, pacerWithClock, START_DEPTH, type Paced } from './playout';

/** L'image numéro `n` : son score sert d'étiquette. */
const frame = (n: number): Frame => ({ ...sampleFrame('IN_GAME'), score: n });
const layout = { type: 'layout', layoutVersion: 2 } as Layout;

/** Un tampon dont on note chaque sortie, avec son heure prévue et l'heure réelle. */
function setUp() {
  const out: { label: string; at: number | undefined }[] = [];
  const label = (message: Paced) => (message.type === 'frame' ? `image ${message.score}` : 'labyrinthe');
  const playout = createPlayout((message, at) => out.push({ label: label(message), at }));
  /** Fait passer le temps de `from` à `to`, avec un coup d'œil toutes les 4 ms. */
  const run = (from: number, to: number) => {
    for (let now = from; now <= to; now += 4) {
      playout.tick(now);
    }
  };
  return { playout, out, run };
}

describe('tampon de lecture', () => {
  it("attend d'avoir trois images avant de commencer", () => {
    const { playout, out } = setUp();
    playout.push(frame(1), 0);
    playout.push(frame(2), 40);
    expect(out).toStrictEqual([]);

    playout.push(frame(3), 80);

    expect(out).toStrictEqual([{ label: 'image 1', at: 80 }]);
  });

  it("ne garde pas indéfiniment une image seule (fin de partie, écran figé)", () => {
    const { playout, out, run } = setUp();
    playout.push(frame(1), 0);

    run(4, START_DEPTH * BEAT_MS);

    expect(out).toStrictEqual([{ label: 'image 1', at: START_DEPTH * BEAT_MS }]);
  });

  it('rend des images arrivées par à-coups à un battement régulier', () => {
    const { playout, out, run } = setUp();
    // une toutes les 40 ms en moyenne, mais irrégulières : en retard, puis collées
    const arrivals = [0, 40, 80, 150, 160, 165, 240, 310, 318, 360, 400, 470, 480, 520];
    let time = 0;
    arrivals.forEach((arrival, index) => {
      run(time, arrival - 1);
      playout.push(frame(index + 1), arrival);
      time = arrival;
    });
    run(time, 700);

    const times = out.map(({ at }) => at!);
    const gaps = times.slice(1).map((at, index) => at - times[index]);
    expect(out.map(({ label }) => label)).toStrictEqual(arrivals.map((_, index) => `image ${index + 1}`));
    // aucun arrêt ni aucune rafale : chaque écart reste à 10 % près d'un battement
    gaps.forEach((gap) => {
      expect(gap).toBeGreaterThanOrEqual(BEAT_MS * 0.9 - 0.001);
      expect(gap).toBeLessThanOrEqual(BEAT_MS * 1.1 + 0.001);
    });
  });

  it('ralentit quand le tampon se vide, accélère quand il déborde', () => {
    const { playout, out } = setUp();
    [0, 1, 2].forEach((n) => playout.push(frame(n), 0));
    // une sortie à 0, puis deux images restent : pas normal
    playout.tick(40);
    expect(out.at(-1)!.at).toBe(40);
    // une sortie à 40, une image reste ; puis plus rien : le battement s'allonge
    playout.tick(80);
    expect(out.at(-1)!.at).toBe(80);
    playout.push(frame(3), 81);
    playout.push(frame(4), 82);
    playout.push(frame(5), 83);
    playout.push(frame(6), 84);
    playout.tick(124);

    expect(out.at(-1)!.label).toBe('image 3');
    expect(out.at(-1)!.at).toBeCloseTo(80 + BEAT_MS * 1.1);
    // trois images restent : le battement raccourcit
    playout.tick(160);
    expect(out.at(-1)!.label).toBe('image 4');
    expect(out.at(-1)!.at).toBeCloseTo(124 + BEAT_MS * 0.9);
  });

  it("repart de maintenant après une longue panne, sans glisser depuis le passé", () => {
    const { playout, out, run } = setUp();
    [0, 1, 2].forEach((n) => playout.push(frame(n), 0));
    run(0, 200);
    playout.push(frame(3), 500);

    expect(out.at(-1)).toStrictEqual({ label: 'image 3', at: 500 });
  });

  it("rattrape d'un coup quand l'onglet a dormi", () => {
    const { playout, out } = setUp();
    for (let n = 1; n <= MAX_DEPTH + 2; n++) {
      playout.push(frame(n), 0);
    }

    // les plus vieilles sortent toutes ensemble ; il en reste deux d'avance
    expect(out).toHaveLength(MAX_DEPTH);
    expect(out.every(({ at }) => at === 0)).toBe(true);
    expect(playout.describe()).toMatch(/^tampon: 2 image/);
  });

  it('garde le labyrinthe à sa place, entre les images', () => {
    const { playout, out } = setUp();
    playout.push(layout, 0);
    expect(out).toStrictEqual([{ label: 'labyrinthe', at: 0 }]);

    [1, 2, 3].forEach((n) => playout.push(frame(n), 10));
    playout.push(layout, 11);
    playout.push(frame(4), 12);
    playout.tick(50);

    expect(out.map(({ label }) => label)).toStrictEqual(['labyrinthe', 'image 1', 'image 2']);
    playout.tick(90);
    expect(out.map(({ label }) => label)).toStrictEqual(['labyrinthe', 'image 1', 'image 2', 'image 3', 'labyrinthe']);
  });

  it("rattrape aussi les labyrinthes pris dans l'attente", () => {
    const { playout, out } = setUp();
    [1, 2, 3].forEach((n) => playout.push(frame(n), 0));
    playout.push(layout, 0);
    for (let n = 4; n <= 10; n++) {
      playout.push(frame(n), 0);
    }

    const labels = out.map(({ label }) => label).slice(0, 5);
    expect(labels).toStrictEqual(['image 1', 'image 2', 'image 3', 'labyrinthe', 'image 4']);
  });

  it('jette les images de la partie précédente', () => {
    const { playout, out, run } = setUp();
    [1, 2].forEach((n) => playout.push(frame(n), 0));
    playout.clear();
    run(0, 400);

    expect(out).toStrictEqual([]);
    expect(playout.describe()).toBe('tampon: 0 image(s), pire écart: 0 ms');
  });

  it("dit pour le mode debug ce qu'il garde et le pire écart entre deux arrivées", () => {
    const { playout } = setUp();
    playout.push(frame(1), 0);
    playout.push(frame(2), 63.4);

    expect(playout.describe()).toBe('tampon: 2 image(s), pire écart: 63 ms');
  });

  it("n'oublie que les écarts de plus d'une seconde", () => {
    const { playout } = setUp();
    playout.push(frame(0), 0);
    playout.push(frame(1), 100);
    playout.clear();
    for (let n = 0; n <= 26; n++) {
      playout.push(frame(n), n === 0 ? 0 : 900 + n * 40);
    }

    expect(playout.describe()).toMatch(/pire écart: 40 ms/);
  });
});

describe('tampon de la page', () => {
  it('rend tout de suite sans tampon, sans heure prévue', () => {
    const release = vi.fn();
    const pacer = immediatePacer(release);
    pacer.push(frame(1));
    pacer.clear();

    expect(release).toHaveBeenCalledWith(frame(1));
    expect(pacer.describe()).toBe('');
  });

  it("ne fait tourner l'horloge que tant que des images attendent", () => {
    let now = 0;
    let tick: () => void = () => undefined;
    const stop = vi.fn();
    const release = vi.fn();
    const every = vi.fn((callback: () => void) => {
      tick = callback;
      return stop;
    });
    const pacer = pacerWithClock(() => now, every)(release);
    pacer.push(frame(1));
    pacer.push(frame(2));
    expect(every).toHaveBeenCalledExactlyOnceWith(expect.any(Function), 4);

    now = START_DEPTH * BEAT_MS;
    tick();
    expect(release).toHaveBeenCalledWith(frame(1), START_DEPTH * BEAT_MS);
    expect(stop).not.toHaveBeenCalled();

    now += BEAT_MS;
    tick();
    expect(release).toHaveBeenCalledWith(frame(2), START_DEPTH * BEAT_MS + BEAT_MS);
    expect(stop).toHaveBeenCalledOnce();
    expect(pacer.describe()).toBe('tampon: 0 image(s), pire écart: 0 ms');
  });

  it("arrête l'horloge quand la partie change", () => {
    const stop = vi.fn();
    const every = vi.fn(() => stop);
    const pacer = pacerWithClock(() => 0, every)(vi.fn());
    pacer.clear();
    expect(stop).not.toHaveBeenCalled();

    pacer.push(frame(1));
    pacer.clear();

    expect(stop).toHaveBeenCalledOnce();
  });

  it("ne lance pas d'horloge pour un labyrinthe rendu tout de suite", () => {
    const every = vi.fn(() => vi.fn());
    const release = vi.fn();
    pacerWithClock(() => 0, every)(release).push(layout);

    expect(release).toHaveBeenCalledWith(layout, 0);
    expect(every).not.toHaveBeenCalled();
  });
});
