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

import { fakeTarget } from '../testing/fake-target';
import { DRIFT_MS, MAX_DELTA, MAX_DRIFT, startChase, type ChaseRun } from './chase';

function fakeRun() {
  const character = () => ({ style: { marginLeft: '', left: '' } });
  const ghosts = Array.from({ length: 4 }, character);
  const lady = character();
  const run = {
    ...fakeTarget(),
    querySelectorAll: (selector: string) => (selector === '.ghost' ? ghosts : [...ghosts, lady]),
  };
  const margins = () => ghosts.map((ghost) => ghost.style.marginLeft);
  const lefts = () => [...ghosts, lady].map((one) => one.style.left);
  return { run, margins, lefts };
}

describe('poursuite du menu', () => {
  beforeEach(() => vi.useFakeTimers());
  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  it('avance ou retarde un peu chaque personnage, et change à intervalle régulier', () => {
    const { run, lefts } = fakeRun();
    let value = 0;
    startChase(run as unknown as ChaseRun, (count) => new Uint8Array(count).fill(value));
    expect(lefts()).toStrictEqual(Array(5).fill(`${-MAX_DRIFT}px`));

    value = 2 * MAX_DRIFT - 1;
    vi.advanceTimersByTime(DRIFT_MS);

    expect(lefts()).toStrictEqual(Array(5).fill(`${MAX_DRIFT - 1}px`));
  });

  it('écarte chaque fantôme derrière le premier, sans dépasser le maximum', () => {
    const { run, margins } = fakeRun();

    startChase(run as unknown as ChaseRun, () => Uint8Array.of(0, MAX_DELTA, MAX_DELTA + 4));

    expect(margins()).toStrictEqual(['', '0px', `${MAX_DELTA}px`, '3px']);
  });

  it('retire les écarts à chaque traversée, pas à chaque ondulation', () => {
    const { run, margins } = fakeRun();
    let value = 1;
    startChase(run as unknown as ChaseRun, (count) => new Uint8Array(count).fill(value));
    value = 2;

    run.emit('animationiteration', { target: 'un fantôme' });
    expect(margins()).toStrictEqual(['', '1px', '1px', '1px']);

    run.emit('animationiteration', { target: run });
    expect(margins()).toStrictEqual(['', '2px', '2px', '2px']);
  });

  it('tire les écarts au hasard par défaut', () => {
    const { run, margins } = fakeRun();
    vi.spyOn(crypto, 'getRandomValues').mockImplementation((array) => {
      (array as Uint8Array).fill(5);
      return array;
    });

    startChase(run as unknown as ChaseRun);

    expect(margins()).toStrictEqual(['', '5px', '5px', '5px']);
  });
});
