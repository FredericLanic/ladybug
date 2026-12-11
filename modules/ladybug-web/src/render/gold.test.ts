import { describe, expect, it } from 'vitest';

import { toGold } from './gold';

describe('or de la vie gagnée', () => {
  it('garde la luminosité relative des couleurs du mur', () => {
    // noir : l'or au plancher (35 %) ; blanc : l'or poussé, plafonné à 255
    expect(toGold(0x000000)).toBe(0x59450d);
    expect(toGold(0xffffff)).toBe(0xfff52d);
  });
});
