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
/**
 * Le point d'entrée s'exécute dès qu'il est importé : chaque test pose une fausse page
 * (juste ce que main.ts utilise), puis l'importe à nouveau.
 */
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { FakePath2D, fakePen } from './testing/fake-pen';
import { padState } from './testing/fake-pad';
import { fakeTarget } from './testing/fake-target';
import { sampleLobby } from './testing/sample-lobby';

const createStage = vi.hoisted(() => vi.fn(() => ({ draw: vi.fn(), setDebug: vi.fn() })));
vi.mock('./render/stage', () => ({ createStage }));

/**
 * Le premier import de la page transforme tous les modules dont elle dépend : pendant le build
 * complet, sur une machine chargée, les 5 s par défaut ne suffisent pas toujours.
 */
const PAGE_IMPORT_TIMEOUT_MS = 20_000;

function fakeElement() {
  return {
    ...fakeTarget(),
    textContent: '',
    value: '',
    disabled: false,
    replaceChildren: vi.fn(),
    querySelectorAll: () => [],
    classList: { add: vi.fn(), remove: vi.fn() },
  };
}

describe('point d’entrée de la page', { timeout: PAGE_IMPORT_TIMEOUT_MS }, () => {
  const opened: string[] = [];
  let socket = fakeTarget();

  beforeEach(() => {
    vi.resetModules();
    opened.length = 0;
    vi.stubGlobal('location', {
      protocol: 'http:',
      host: 'localhost:8080',
      origin: 'http://localhost:8080',
      search: '',
    });
    // l'intro du studio est déjà vue : le menu s'ouvre tout de suite
    vi.stubGlobal('sessionStorage', { getItem: () => 'true' });
    vi.stubGlobal('window', fakeTarget());
    vi.stubGlobal('navigator', { language: 'fr-FR' });
    vi.stubGlobal('Option', function Option(label: string, value: string) {
      return { label, value };
    });
    vi.stubGlobal('WebSocket', function WebSocket(url: string) {
      opened.push(url);
      socket = fakeTarget();
      return { ...socket, send: vi.fn() };
    });
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('ouvre la liaison et prépare la page', async () => {
    const elements = new Map<string, ReturnType<typeof fakeElement>>();
    const querySelector = (selector: string) => {
      const element = fakeElement();
      elements.set(selector, element);
      return element;
    };
    const createElement = (tag: string) => ({ tag, className: '', value: '', parts: [] as unknown[], addEventListener: vi.fn(), append(...parts: unknown[]) { this.parts.push(...parts); } });
    vi.stubGlobal('Image', function Image() {
      return { src: '', alt: 'x' };
    });
    vi.stubGlobal('document', { querySelector, createElement, documentElement: {}, querySelectorAll: () => [] });

    await import('./main');

    expect(opened).toStrictEqual(['ws://localhost:8080/game']);
    expect(elements.get('#info')?.textContent).toBe('Connexion au serveur…');
    expect(elements.get('#room')).toHaveProperty('hidden', true);
    // les Crédits donnent la version du pom.xml
    expect(elements.get('#version')?.textContent).toMatch(/^Version \d+\.\d+\.\d+/);
    // l'icône de copie passe par le presse-papiers du navigateur
    const writeText = vi.fn().mockResolvedValue(undefined);
    vi.stubGlobal('navigator', { language: 'fr-FR', clipboard: { writeText } });
    elements.get('#copy-code')?.emit('click');
    expect(writeText).toHaveBeenCalledWith('');
    // la salle remplit les listes
    socket.emit('message', { data: JSON.stringify({ type: 'welcome', protocolVersion: 10, playerName: 'joueur-1' }) });
    socket.emit('message', { data: JSON.stringify(sampleLobby()) });
    expect(elements.get('#size')?.replaceChildren).toHaveBeenCalledWith(
      { label: 'Choisir…', value: '0' },
      { label: '1', value: '1' },
      { label: '2', value: '2' },
      { label: '3', value: '3' },
      { label: '4', value: '4' },
    );
    // mon image, et une ligne par autre personne avec la sienne
    expect(elements.get('#portrait')?.replaceChildren).toHaveBeenCalledWith(
      expect.objectContaining({ tag: 'span', className: 'portrait', parts: [expect.objectContaining({ alt: '' })] }),
    );
    socket.emit('message', {
      data: JSON.stringify(sampleLobby({ players: [{ name: 'joueur-2', character: null, ready: false, organizer: true }] })),
    });
    expect(elements.get('#players')?.replaceChildren).toHaveBeenLastCalledWith(
      expect.objectContaining({ tag: 'div', parts: ['Spectateur'] }),
    );
    expect(createStage).toHaveBeenCalledWith(elements.get('#game'), expect.any(Function));
    // une panne du dessin s'affiche dans la page
    const [, failed] = createStage.mock.calls[0] as unknown as [unknown, (reason: string) => void];
    failed('panne');
    expect(elements.get('#notice')?.textContent).toBe('panne');
  });

  it('ouvre le son au premier geste seulement, avec les .wav du jeu', async () => {
    const elements = new Map<string, ReturnType<typeof fakeElement>>();
    const querySelector = (selector: string) => {
      const element = elements.get(selector) ?? fakeElement();
      elements.set(selector, element);
      return element;
    };
    const page = fakeTarget();
    vi.stubGlobal('window', page);
    vi.stubGlobal('document', { querySelector, documentElement: {}, querySelectorAll: () => [] });
    const resume = vi.fn().mockResolvedValue(undefined);
    const AudioContext = vi.fn(function () {
      return { resume, decodeAudioData: vi.fn(async (data: unknown) => data) };
    });
    vi.stubGlobal('AudioContext', AudioContext);
    const fetch = vi.fn(async () => ({ arrayBuffer: async () => new ArrayBuffer(0) }));
    vi.stubGlobal('fetch', fetch);
    const stored = { getItem: vi.fn(() => null), setItem: vi.fn() };
    vi.stubGlobal('localStorage', stored);

    await import('./main');
    expect(AudioContext).not.toHaveBeenCalled();
    page.emit('click', {});
    page.emit('keydown', { key: 'a' });

    expect(AudioContext).toHaveBeenCalledOnce();
    expect(resume).toHaveBeenCalledTimes(2);
    expect(fetch).toHaveBeenCalledWith(expect.stringMatching(/ladybug_chomp.*\.wav/));
    elements.get('#mute')?.emit('click');
    expect(stored.setItem).toHaveBeenCalledWith('ladybug.muted', 'true');
  });

  it('lit la manette une fois branchée, si la page est devant', async () => {
    vi.useFakeTimers();
    const page = fakeTarget();
    const getGamepads = vi.fn(() => []);
    const hasFocus = vi.fn(() => true);
    const AudioContext = vi.fn(function () {
      return { resume: vi.fn().mockResolvedValue(undefined), decodeAudioData: vi.fn(async (data: unknown) => data) };
    });
    vi.stubGlobal('AudioContext', AudioContext);
    vi.stubGlobal('fetch', vi.fn(async () => ({ arrayBuffer: async () => new ArrayBuffer(0) })));
    vi.stubGlobal('window', page);
    vi.stubGlobal('navigator', { language: 'fr-FR', getGamepads });
    vi.stubGlobal('document', { querySelector: () => fakeElement(), documentElement: {}, querySelectorAll: () => [], hasFocus });

    await import('./main');
    getGamepads.mockClear();
    vi.advanceTimersByTime(100);
    expect(getGamepads).not.toHaveBeenCalled();

    getGamepads.mockReturnValue([padState()] as never);
    page.emit('gamepadconnected');
    vi.advanceTimersByTime(100);
    expect(hasFocus).toHaveBeenCalledTimes(2);

    // un bouton de la manette essaie d'ouvrir le son, comme un clic
    expect(AudioContext).not.toHaveBeenCalled();
    getGamepads.mockReturnValue([padState({ buttons: ['A'] })] as never);
    vi.advanceTimersByTime(40);
    expect(AudioContext).toHaveBeenCalledOnce();

    getGamepads.mockReturnValue([]);
    page.emit('gamepaddisconnected');
    getGamepads.mockClear();
    vi.advanceTimersByTime(100);
    expect(getGamepads).not.toHaveBeenCalled();
    vi.useRealTimers();
  });

  it('joue l’intro avant d’ouvrir le menu', async () => {
    const { pen, drawn } = fakePen();
    const elements = new Map<string, object>();
    const cover = { ...fakeElement(), hidden: false, clientWidth: 1000, clientHeight: 735, getContext: () => pen };
    elements.set('#intro', cover);
    const querySelector = (selector: string) => {
      const element = elements.get(selector) ?? fakeElement();
      elements.set(selector, element);
      return element;
    };
    vi.stubGlobal('document', { querySelector, documentElement: {}, querySelectorAll: () => [] });
    vi.stubGlobal('Image', function Image() {
      return { complete: false };
    });
    vi.stubGlobal('Path2D', FakePath2D);
    vi.stubGlobal('devicePixelRatio', 1);
    const matchMedia = vi.fn(() => ({ matches: false }));
    vi.stubGlobal('matchMedia', matchMedia);
    const seen = { getItem: () => null, setItem: vi.fn() };
    vi.stubGlobal('sessionStorage', seen);
    const frames: ((now: number) => void)[] = [];
    vi.stubGlobal('requestAnimationFrame', (callback: (now: number) => void) => frames.push(callback));

    await import('./main');
    frames.shift()?.(0);

    expect(matchMedia).toHaveBeenCalledWith('(prefers-reduced-motion: reduce)');
    expect(drawn.length).toBeGreaterThan(0);
    expect(opened).toStrictEqual([]);
    expect(elements.get('main')).toHaveProperty('inert', true);
    expect(seen.setItem).toHaveBeenCalledOnce();

    cover.emit('click');

    expect(opened).toStrictEqual(['ws://localhost:8080/game']);
    expect(cover.hidden).toBe(true);
    expect(elements.get('main')).toHaveProperty('inert', false);
  });

  it('signale un élément absent de la page', async () => {
    vi.stubGlobal('document', { querySelector: () => null });

    await expect(import('./main')).rejects.toThrow('#notice');
  });
});
