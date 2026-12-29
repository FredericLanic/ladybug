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
import { vi } from 'vitest';

import { BUTTON_INDEX, listenGamepad, type PadButton, type PadListener, type PadState, type PadTarget } from '../input/gamepad';
import { fakeTarget } from './fake-target';

interface PadInput {
  buttons?: PadButton[];
  /** Les sticks : gauche horizontal, gauche vertical, droit horizontal, droit vertical. */
  axes?: number[];
}

/** Pour les tests : l'état d'une manette branchée. */
export function padState({ buttons = [], axes = [0, 0, 0, 0] }: PadInput = {}): PadState {
  return {
    mapping: 'standard',
    axes,
    buttons: Array.from({ length: 17 }, (_, index) => ({ pressed: buttons.some((button) => BUTTON_INDEX[button] === index) })),
  };
}

/** Pour les tests : un navigateur dont on règle la manette, l'heure et la fenêtre active. */
export function fakePad() {
  const target = fakeTarget();
  let pads: (PadState | null)[] = [];
  let focused = true;
  let now = 0;
  const playEffect = vi.fn(async () => 'complete' as const);
  let read: (() => void) | null = null;

  return {
    playEffect,
    plug: (listener: PadListener) =>
      listenGamepad(
        target as unknown as PadTarget,
        {
          pads: () => pads,
          hasFocus: () => focused,
          now: () => now,
          every: (callback) => {
            read = callback;
            return () => {
              read = null;
            };
          },
        },
        listener,
      ),
    /** Branche la manette ; sa première lecture sert de départ. */
    connect(input: PadInput = {}) {
      pads = [null, { ...padState(input), vibrationActuator: { playEffect } }];
      target.emit('gamepadconnected');
      read?.();
    },
    disconnect() {
      pads = [null, null];
      target.emit('gamepaddisconnected');
    },
    /** Une lecture de plus, `elapsed` millisecondes après la précédente. */
    hold(input: PadInput, elapsed = 40) {
      pads = [null, { ...padState(input), vibrationActuator: { playEffect } }];
      now += elapsed;
      read?.();
    },
    /** Un appui bref. */
    press(button: PadButton) {
      this.hold({ buttons: [button] });
      this.hold({});
    },
    set(state: PadState | null) {
      pads = [state];
      read?.();
    },
    focus(has: boolean) {
      focused = has;
    },
    isRead: () => read !== null,
  };
}
