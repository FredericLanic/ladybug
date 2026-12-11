import { describe, expect, it, vi } from 'vitest';

import { fakeTarget } from '../testing/fake-target';
import { listenKeyboard, type KeyTarget } from './keyboard';

function press(key: string, { playing = true } = {}) {
  const target = fakeTarget();
  const move = vi.fn();
  const preventDefault = vi.fn();
  const debug = vi.fn();
  listenKeyboard(target as unknown as KeyTarget, () => playing, move, debug);
  target.emit('keydown', { key, preventDefault });
  return { move, preventDefault, debug, target };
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

  it('bascule le mode debug avec Entrée, une fois par appui', () => {
    const { debug, move, target } = press('Enter', { playing: false });

    target.emit('keydown', { key: 'Enter', repeat: true });

    expect(debug).toHaveBeenCalledOnce();
    expect(move).not.toHaveBeenCalled();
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
    listenKeyboard(target as unknown as KeyTarget, () => playing, move, vi.fn());
    const held = { key: 'ArrowUp', repeat: true, preventDefault: vi.fn() };

    target.emit('keydown', held);
    playing = true;
    target.emit('keydown', held);

    expect(move).toHaveBeenCalledExactlyOnceWith('UP');
  });
});
