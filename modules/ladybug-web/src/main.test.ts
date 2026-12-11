/**
 * Le point d'entrée s'exécute dès qu'il est importé : chaque test pose une fausse page
 * (juste ce que main.ts utilise), puis l'importe à nouveau.
 */
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { fakeTarget } from './testing/fake-target';

const createStage = vi.hoisted(() => vi.fn(() => ({ draw: vi.fn(), setDebug: vi.fn() })));
vi.mock('./render/stage', () => ({ createStage }));

function fakeElement() {
  return { ...fakeTarget(), textContent: '', value: '', disabled: false, replaceChildren: vi.fn() };
}

describe('point d’entrée de la page', () => {
  const opened: string[] = [];

  beforeEach(() => {
    vi.resetModules();
    opened.length = 0;
    vi.stubGlobal('location', { protocol: 'http:', host: 'localhost:8080' });
    vi.stubGlobal('window', fakeTarget());
    vi.stubGlobal('Option', function Option(name: string) {
      return { name };
    });
    vi.stubGlobal('WebSocket', function WebSocket(url: string) {
      opened.push(url);
      return { ...fakeTarget(), send: vi.fn() };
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
    vi.stubGlobal('document', { querySelector });

    await import('./main');

    expect(opened).toStrictEqual(['ws://localhost:8080/game']);
    expect(elements.get('#info')?.textContent).toBe('Connexion au serveur…');
    expect(elements.get('#character')?.replaceChildren).toHaveBeenCalledWith({ name: 'Ladybug' });
    expect(createStage).toHaveBeenCalledWith(elements.get('#game'), expect.any(Function));
    // une panne du dessin s'affiche dans la page
    const [, failed] = createStage.mock.calls[0] as unknown as [unknown, (reason: string) => void];
    failed('panne');
    expect(elements.get('#notice')?.textContent).toBe('panne');
  });

  it('signale un élément absent de la page', async () => {
    vi.stubGlobal('document', { querySelector: () => null });

    await expect(import('./main')).rejects.toThrow('#notice');
  });
});
