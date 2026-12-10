/**
 * Le point d'entrée s'exécute dès qu'il est importé : chaque test pose une fausse page
 * (juste ce que main.ts utilise), puis l'importe à nouveau.
 */
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

describe('point d’entrée de la page', () => {
  beforeEach(() => {
    vi.resetModules();
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('écrit dans la zone prévue pour le jeu', async () => {
    const app = { textContent: '' };
    const querySelector = vi.fn().mockReturnValue(app);
    vi.stubGlobal('document', { querySelector });

    await import('./main');

    expect(querySelector).toHaveBeenCalledWith('#app');
    expect(app.textContent).toBe('Ladybug');
  });

  it('ne fait rien si la page n’a pas de zone de jeu', async () => {
    vi.stubGlobal('document', { querySelector: () => null });

    await expect(import('./main')).resolves.toBeDefined();
  });
});
