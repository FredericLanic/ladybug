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
import { afterEach, describe, expect, it, vi } from 'vitest';

import { fakeTarget } from '../testing/fake-target';
import { type IntroPage, playIntro, rememberIntro, shouldPlayIntro, type Visit } from './intro';
import { END } from './timeline';

function forbidden(): never {
  throw new Error('stockage interdit');
}

const FIRST_VISIT: Visit = { search: '', storage: () => ({ getItem: () => null }), prefersReducedMotion: () => false };

describe('faut-il jouer l’intro', () => {
  it('oui à la première visite, même sans stockage', () => {
    expect(shouldPlayIntro(FIRST_VISIT)).toBe(true);
    expect(shouldPlayIntro({ ...FIRST_VISIT, storage: forbidden })).toBe(true);
  });

  it('non pour un invité, ni si l’appareil évite les animations', () => {
    expect(shouldPlayIntro({ ...FIRST_VISIT, search: '?session=ABCD' })).toBe(false);
    expect(shouldPlayIntro({ ...FIRST_VISIT, prefersReducedMotion: () => true })).toBe(false);
  });

  it('non si l’onglet l’a déjà vue', () => {
    const kept = new Map<string, string>();
    const storage = () => ({ getItem: (key: string) => kept.get(key) ?? null, setItem: (key: string, value: string) => void kept.set(key, value) });

    rememberIntro(storage);

    expect(shouldPlayIntro({ ...FIRST_VISIT, storage })).toBe(false);
  });

  it('se passe du stockage s’il est interdit', () => {
    expect(() => rememberIntro(forbidden)).not.toThrow();
  });
});

describe('intro à l’écran', () => {
  function start(draw = vi.fn()) {
    const cover = { ...fakeTarget(), hidden: false };
    const content = { inert: false };
    const keys = fakeTarget();
    const frames: ((now: number) => void)[] = [];
    const whenOver = vi.fn();
    const page = { cover, content, keys, nextFrame: (callback: (now: number) => void) => frames.push(callback) };
    playIntro(page as unknown as IntroPage, draw, whenOver);
    return { cover, content, keys, frames, draw, whenOver, show: (now: number) => frames.shift()?.(now) };
  }

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('dessine depuis zéro, quelle que soit l’heure, puis rend la page', () => {
    const { cover, content, draw, frames, whenOver, show } = start();
    show(50_000);
    show(50_016);
    expect(draw.mock.calls).toStrictEqual([[0], [16]]);
    expect(content.inert).toBe(true);
    expect(whenOver).not.toHaveBeenCalled();

    show(50_000 + END);

    expect(whenOver).toHaveBeenCalledOnce();
    expect(cover.hidden).toBe(true);
    expect(content.inert).toBe(false);
    expect(frames).toHaveLength(0);
  });

  it('un clic la passe, une seule fois', () => {
    const { cover, draw, whenOver, show } = start();

    cover.emit('click');
    cover.emit('click');
    show(0);

    expect(whenOver).toHaveBeenCalledOnce();
    expect(draw).not.toHaveBeenCalled();
  });

  it('une touche la passe au relâchement', () => {
    const { keys, whenOver } = start();

    keys.emit('keydown', { repeat: false });
    expect(whenOver).not.toHaveBeenCalled();
    keys.emit('keyup');

    expect(whenOver).toHaveBeenCalledOnce();
  });

  it('la touche qui a ouvert la page ne la passe pas', () => {
    const { keys, whenOver } = start();

    keys.emit('keydown', { repeat: true });
    keys.emit('keyup');

    expect(whenOver).not.toHaveBeenCalled();
  });

  it('laisse la place au menu si le dessin échoue', () => {
    const warn = vi.spyOn(console, 'warn').mockImplementation(() => {});
    const { whenOver, frames, show } = start(vi.fn(forbidden));

    show(0);

    expect(whenOver).toHaveBeenCalledOnce();
    expect(frames).toHaveLength(0);
    expect(warn).toHaveBeenCalledOnce();
  });
});
