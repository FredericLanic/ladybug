import { describe, expect, it } from 'vitest';

import { sampleFrame } from '../testing/sample-frame';
import { describeDebug } from './debug-panel';

describe('panneau debug', () => {
  it('donne la position, l’état et la vitesse de chacun', () => {
    const frame = sampleFrame('IN_GAME');

    const text = describeDebug(frame);

    expect(text).toContain(`${frame.ladybug.name}\n  pos: `);
    expect(text).toContain(`${frame.ghosts[0].name}\n  pos: `);
    expect(text).toContain(`style: ${frame.ghosts[0].moveStyle}`);
  });
});
