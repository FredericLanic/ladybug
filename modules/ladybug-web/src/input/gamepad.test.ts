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

import { fakePad, padState } from '../testing/fake-pad';
import { noPad } from './gamepad';

function setUp() {
  const pad = fakePad();
  const listener = { pressed: vi.fn(), released: vi.fn(), pushed: vi.fn(), steered: vi.fn() };
  const rumble = pad.plug(listener);
  return { pad, rumble, ...listener };
}

describe('manette', () => {
  it('ne lit rien sans manette, et s’arrête quand elle part', () => {
    const { pad } = setUp();
    expect(pad.isRead()).toBe(false);

    pad.connect();
    expect(pad.isRead()).toBe(true);
    pad.disconnect();
    expect(pad.isRead()).toBe(false);
  });

  it('lit une manette branchée avant elle, sans compter le bouton tenu', () => {
    const pad = fakePad();
    pad.connect({ buttons: ['A'] });
    const pressed = vi.fn();
    pad.plug({ pressed, released: vi.fn(), pushed: vi.fn(), steered: vi.fn() });

    pad.hold({ buttons: ['A'] });
    expect(pressed).not.toHaveBeenCalled();
    pad.hold({});
    pad.hold({ buttons: ['B'] });
    expect(pressed.mock.calls).toStrictEqual([['B']]);
  });

  it.each(['A', 'B', 'VIEW', 'MENU', 'UP', 'DOWN', 'LEFT', 'RIGHT'] as const)('signale %s une seule fois tant qu’il est tenu', (button) => {
    const { pad, pressed, released } = setUp();
    pad.connect();

    pad.hold({ buttons: [button] });
    pad.hold({ buttons: [button] });
    expect(pressed.mock.calls).toStrictEqual([[button]]);
    expect(released).not.toHaveBeenCalled();

    pad.hold({});
    expect(released.mock.calls).toStrictEqual([[button]]);
  });

  it('ne compte pas un bouton déjà enfoncé au branchement', () => {
    const { pad, pressed } = setUp();
    pad.connect({ buttons: ['A'] });
    pad.hold({ buttons: ['A'] });

    expect(pressed).not.toHaveBeenCalled();
  });

  it.each([
    ['le haut', [0, -1, 0, 0], 'UP'],
    ['le bas', [0, 1, 0, 0], 'DOWN'],
    ['la gauche', [-1, 0, 0, 0], 'LEFT'],
    ['la droite', [1, 0, 0, 0], 'RIGHT'],
    ['le stick droit', [0, 0, 1, 0], 'RIGHT'],
    ['l’axe le plus poussé', [0.5, -0.9, 0, 0], 'UP'],
    ['la limite de la zone morte', [0.45, 0, 0, 0], 'RIGHT'],
  ])('dirige vers %s', (_, axes, direction) => {
    const { pad, steered } = setUp();
    pad.connect();
    pad.hold({ axes });

    expect(steered.mock.calls).toStrictEqual([[direction]]);
  });

  it('ignore un stick presque au repos, et une manette sans stick', () => {
    const { pad, steered, pushed } = setUp();
    pad.connect();
    pad.hold({ axes: [0.44, -0.44, 0.44, 0.44] });
    pad.hold({ axes: [] });

    expect(steered).not.toHaveBeenCalled();
    expect(pushed).not.toHaveBeenCalled();
  });

  it('répète la direction tenue dix fois par seconde, et un changement aussitôt', () => {
    const { pad, steered } = setUp();
    const right = { axes: [1, 0, 0, 0] };
    pad.connect();

    pad.hold(right);
    pad.hold(right, 99);
    expect(steered).toHaveBeenCalledTimes(1);
    pad.hold(right, 1);
    expect(steered).toHaveBeenCalledTimes(2);
    pad.hold({ axes: [0, 1, 0, 0] }, 1);
    expect(steered).toHaveBeenLastCalledWith('DOWN');
  });

  it('signale chaque poussée du stick gauche une fois, pas celles du droit', () => {
    const { pad, pushed } = setUp();
    pad.connect();

    pad.hold({ axes: [0, 1, 0, 0] });
    pad.hold({ axes: [0, 1, 0, 0] });
    pad.hold({});
    pad.hold({ axes: [0, 0, 0, 1] });
    pad.hold({ axes: [0, 1, 0, 0] });

    expect(pushed.mock.calls).toStrictEqual([['DOWN'], ['DOWN']]);
  });

  it('se tait quand le joueur est dans une autre fenêtre, sans appui surprise au retour', () => {
    const { pad, pressed, released, steered } = setUp();
    pad.connect();
    pad.hold({ buttons: ['VIEW'] });
    pressed.mockClear();

    pad.focus(false);
    pad.hold({ buttons: ['A'], axes: [1, 0, 0, 0] });
    expect(released.mock.calls).toStrictEqual([['VIEW']]);
    expect(steered).not.toHaveBeenCalled();

    pad.focus(true);
    pad.hold({ buttons: ['A'] });
    expect(pressed).not.toHaveBeenCalled();
  });

  it('relâche les boutons d’une manette débranchée', () => {
    const { pad, released } = setUp();
    pad.connect();
    pad.hold({ buttons: ['VIEW'] });

    pad.disconnect();

    expect(released.mock.calls).toStrictEqual([['VIEW']]);
  });

  it('ignore une manette dont la disposition est inconnue ou incomplète', () => {
    const { pad, pressed } = setUp();
    pad.connect();

    pad.set({ ...padState({ buttons: ['A'] }), mapping: '' });
    pad.set({ ...padState(), buttons: [] });
    pad.set({ ...padState(), buttons: [] });

    expect(pressed).not.toHaveBeenCalled();
  });

  it('garde une seule lecture quand une seconde manette arrive', () => {
    const { pad, pressed } = setUp();
    pad.connect();
    pad.connect();
    pad.press('A');

    expect(pressed).toHaveBeenCalledOnce();
  });

  it('fait vibrer la manette de la page affichée', () => {
    const { pad, rumble } = setUp();
    rumble(100);
    expect(pad.playEffect).not.toHaveBeenCalled();

    pad.connect();
    rumble(100);
    expect(pad.playEffect).toHaveBeenCalledWith('dual-rumble', { duration: 100, weakMagnitude: 0.5 });

    pad.focus(false);
    rumble(100);
    expect(pad.playEffect).toHaveBeenCalledOnce();
  });

  it('continue sans vibration quand la manette ne sait pas le faire', async () => {
    const warn = vi.spyOn(console, 'warn').mockImplementation(() => {});
    const { pad, rumble } = setUp();
    pad.connect();
    const refusal = new Error('NotSupportedError');
    pad.playEffect.mockRejectedValueOnce(refusal);
    rumble(50);
    await vi.waitFor(() => expect(warn).toHaveBeenCalledWith('La manette ne vibre pas', refusal));
    warn.mockRestore();

    pad.set(padState());
    expect(() => rumble(50)).not.toThrow();
  });

  it('laisse une page sans manette', () => {
    expect(() => noPad({ pressed: vi.fn(), released: vi.fn(), pushed: vi.fn(), steered: vi.fn() })(50)).not.toThrow();
  });
});
