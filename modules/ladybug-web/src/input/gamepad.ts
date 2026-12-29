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
/** La manette Xbox, lue à intervalle régulier : le navigateur ne prévient pas quand un bouton change. */
import type { MoveDirection } from '../protocol/messages';

/** Les boutons utiles ; VIEW est ⧉, MENU est ≡, les quatre directions sont celles de la croix. */
export type PadButton = 'A' | 'B' | 'VIEW' | 'MENU' | MoveDirection;

/** Leur place dans la disposition « standard » du navigateur. */
export const BUTTON_INDEX: Record<PadButton, number> = {
  A: 0,
  B: 1,
  VIEW: 8,
  MENU: 9,
  UP: 12,
  DOWN: 13,
  LEFT: 14,
  RIGHT: 15,
};
const BUTTONS = Object.keys(BUTTON_INDEX) as PadButton[];

const LEFT_STICK = 0;
const RIGHT_STICK = 2;
/** En deçà, le stick est au repos ; la même valeur qu'au bureau. */
const DEAD_ZONE = 0.45;
/** Un battement du jeu, comme la lecture des manettes au bureau. */
const READ_MS = 40;
/** Un stick tenu se répète, car le serveur oublie la direction à chaque niveau ; mais au-delà de 60 messages par seconde il coupe la liaison. */
const REPEAT_MS = 100;

/** La force du moteur de droite, le seul utilisé au bureau. */
const RUMBLE_STRENGTH = 0.5;

/** Ce que fait le joueur avec sa manette. */
export interface PadListener {
  /** Un bouton vient d'être enfoncé. */
  pressed(button: PadButton): void;
  released(button: PadButton): void;
  /** Le stick gauche vient d'être poussé : un seul appel par poussée. */
  pushed(direction: MoveDirection): void;
  /** Un des sticks est tenu : l'appel se répète. */
  steered(direction: MoveDirection): void;
}

export type PadTarget = Pick<Window, 'addEventListener'>;
export type PadState = Pick<Gamepad, 'mapping' | 'axes'> & {
  buttons: readonly Pick<GamepadButton, 'pressed'>[];
  /** Absent quand le navigateur ne sait pas faire vibrer la manette. */
  vibrationActuator?: Pick<GamepadHapticActuator, 'playEffect'> | null;
};

/** Ce que la lecture demande au navigateur. */
export interface PadBrowser {
  pads(): readonly (PadState | null)[];
  /** Faux quand le joueur est dans une autre fenêtre, le jeu du bureau par exemple. */
  hasFocus(): boolean;
  now(): number;
  /** Répète l'appel ; le résultat l'arrête. */
  every(callback: () => void, milliseconds: number): () => void;
}

/** Fait vibrer la manette, s'il y en a une. */
export type Rumble = (milliseconds: number) => void;

/** Branche un joueur sur sa manette. */
export type PadPlug = (listener: PadListener) => Rumble;

/** Pour une page sans manette. */
export const noPad: PadPlug = () => () => {};

/** La direction la plus franche du stick, ou rien s'il est au repos. */
function directionOf(pad: PadState, stick: number): MoveDirection | null {
  const x = pad.axes[stick] ?? 0;
  const y = pad.axes[stick + 1] ?? 0;
  if (Math.max(Math.abs(x), Math.abs(y)) < DEAD_ZONE) {
    return null;
  }
  if (Math.abs(x) > Math.abs(y)) {
    return x > 0 ? 'RIGHT' : 'LEFT';
  }
  // pour le navigateur, le haut est négatif
  return y > 0 ? 'DOWN' : 'UP';
}

interface Reading {
  held: Set<PadButton>;
  leftStick: MoveDirection | null;
}

/** Compare chaque lecture à la précédente pour reconnaître les appuis. */
function createReader(browser: PadBrowser, listener: PadListener): () => void {
  // absente : la prochaine lecture sert de départ, ce qui est déjà enfoncé n'est pas un appui
  let previous: Reading | null = null;
  let steered: MoveDirection | null = null;
  let steeredAt = 0;

  const forget = () => {
    previous?.held.forEach((button) => listener.released(button));
    previous = null;
    steered = null;
  };

  const steer = (direction: MoveDirection | null) => {
    const now = browser.now();
    if (direction !== null && (direction !== steered || now - steeredAt >= REPEAT_MS)) {
      steeredAt = now;
      listener.steered(direction);
    }
    steered = direction;
  };

  const compare = (before: Reading, after: Reading) => {
    BUTTONS.filter((button) => before.held.has(button) && !after.held.has(button)).forEach((button) => listener.released(button));
    BUTTONS.filter((button) => after.held.has(button) && !before.held.has(button)).forEach((button) => listener.pressed(button));
    if (after.leftStick !== null && after.leftStick !== before.leftStick) {
      listener.pushed(after.leftStick);
    }
  };

  return () => {
    const pad = findPad(browser);
    if (pad === undefined || !browser.hasFocus()) {
      forget();
      return;
    }
    const before = previous;
    const after = {
      held: new Set(BUTTONS.filter((button) => pad.buttons[BUTTON_INDEX[button]]?.pressed)),
      leftStick: directionOf(pad, LEFT_STICK),
    };
    previous = after;
    if (before !== null) {
      compare(before, after);
    }
    steer(after.leftStick ?? directionOf(pad, RIGHT_STICK));
  };
}

/** Une page, un joueur, une manette : la première dont la disposition est connue. */
function findPad(browser: PadBrowser): PadState | undefined {
  return browser.pads().find((pad) => pad?.mapping === 'standard') ?? undefined;
}

/** Lit la manette tant qu'il y en a une de branchée ; le résultat la fait vibrer. */
export function listenGamepad(target: PadTarget, browser: PadBrowser, listener: PadListener): Rumble {
  const read = createReader(browser, listener);
  let stop: (() => void) | null = null;
  const start = () => {
    stop ??= browser.every(read, READ_MS);
  };

  target.addEventListener('gamepadconnected', start);
  // déjà branchée, pendant l'intro par exemple : le navigateur ne l'annoncera plus
  if (findPad(browser) !== undefined) {
    start();
  }
  target.addEventListener('gamepaddisconnected', () => {
    // relâche les boutons de la manette partie
    read();
    if (findPad(browser) === undefined) {
      stop?.();
      stop = null;
    }
  });

  return (duration) => {
    if (browser.hasFocus()) {
      findPad(browser)
        ?.vibrationActuator?.playEffect('dual-rumble', { duration, weakMagnitude: RUMBLE_STRENGTH })
        .catch((error: unknown) => console.warn('La manette ne vibre pas', error));
    }
  };
}
