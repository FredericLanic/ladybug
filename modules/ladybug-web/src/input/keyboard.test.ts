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

import { fakeTarget } from '../testing/fake-target';
import { listenKeyboard, type KeyTarget } from './keyboard';

function press(key: string, { playing = true } = {}) {
  const target = fakeTarget();
  const move = vi.fn();
  const preventDefault = vi.fn();
  const debug = vi.fn();
  const escape = vi.fn();
  listenKeyboard(target as unknown as KeyTarget, () => playing, move, debug, escape);
  target.emit('keydown', { key, preventDefault });
  return { move, preventDefault, debug, escape, target };
}

describe('clavier', () => {
  it.each([
    ['ArrowUp', 'UP'],
    ['ArrowDown', 'DOWN'],
    ['ArrowLeft', 'LEFT'],
    ['ArrowRight', 'RIGHT'],
  ])('envoie %s comme %s', (key, direction) => {
    const { move, preventDefault } = press(key);

    expect(move).toHaveBeenCalledWith(direction);
    expect(preventDefault).toHaveBeenCalled();
  });

  it('signale Échap, une fois par appui', () => {
    const { escape, target } = press('Escape');

    target.emit('keydown', { key: 'Escape', repeat: true });

    expect(escape).toHaveBeenCalledOnce();
  });

  it('laisse Entrée répondre à la question de sortie', () => {
    const { debug, target } = press('Tab');

    target.emit('keydown', { key: 'Enter', target: { dataset: { confirm: '' } } });

    expect(debug).not.toHaveBeenCalled();
  });

  it('bascule le mode debug avec Entrée, une fois par appui', () => {
    const { debug, move, target } = press('Enter', { playing: false });

    target.emit('keydown', { key: 'Enter', repeat: true });

    expect(debug).toHaveBeenCalledOnce();
    expect(move).not.toHaveBeenCalled();
  });

  it('n’actionne pas le bouton sélectionné quand Entrée est tapée en pleine partie', () => {
    expect(press('Enter').preventDefault).toHaveBeenCalled();
    expect(press('Enter', { playing: false }).preventDefault).not.toHaveBeenCalled();
  });

  it('laisse Entrée à la saisie du code', () => {
    const target = fakeTarget();
    const debug = vi.fn();
    listenKeyboard(target as unknown as KeyTarget, () => false, vi.fn(), debug, vi.fn());

    target.emit('keydown', { key: 'Enter', target: { type: 'text' } });

    expect(debug).not.toHaveBeenCalled();
  });

  it('laisse les autres touches au navigateur', () => {
    const { move, preventDefault } = press('a');

    expect(move).not.toHaveBeenCalled();
    expect(preventDefault).not.toHaveBeenCalled();
  });

  it('laisse les flèches au navigateur hors d’une partie', () => {
    const { move, preventDefault } = press('ArrowUp', { playing: false });

    expect(move).not.toHaveBeenCalled();
    expect(preventDefault).not.toHaveBeenCalled();
  });

  it('prend en compte une touche tenue dès que la partie commence', () => {
    const target = fakeTarget();
    const move = vi.fn();
    let playing = false;
    listenKeyboard(target as unknown as KeyTarget, () => playing, move, vi.fn(), vi.fn());
    const held = { key: 'ArrowUp', repeat: true, preventDefault: vi.fn() };

    target.emit('keydown', held);
    playing = true;
    target.emit('keydown', held);

    expect(move).toHaveBeenCalledExactlyOnceWith('UP');
  });
});
