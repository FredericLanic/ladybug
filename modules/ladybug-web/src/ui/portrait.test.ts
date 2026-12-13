import { describe, expect, it } from 'vitest';

import { portraitOf } from './portrait';

describe('image d’un personnage', () => {
  it('empile le corps, les yeux et le chapeau d’un fantôme', () => {
    expect(portraitOf('Blinky', { Blinky: 'RED' })).toStrictEqual(['red', 'eyesRight', 'hat']);
  });

  it('montre la coccinelle', () => {
    expect(portraitOf('Ladybug', {})).toStrictEqual(['ladybug', 'ladybugLogo']);
  });

  it('ne montre rien tant que la couleur est inconnue', () => {
    expect(portraitOf('Blinky', {})).toStrictEqual([]);
  });
});
