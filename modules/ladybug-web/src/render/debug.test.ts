import { describe, expect, it } from 'vitest';

import type { Ghost, Layout } from '../protocol/messages';
import { sampleFrame } from '../testing/sample-frame';
import { debugShapes } from './debug';

const layout: Layout = {
  type: 'layout',
  layoutVersion: 1,
  nbrBlocksByLine: 5,
  nbrLines: 5,
  levelRendering: 'LINES_RENDERING',
  cells: [],
  debugHiddenCells: [{ x: 2, y: 1 }],
};
const frame = sampleFrame('IN_GAME');
const ghost: Ghost = {
  ...frame.ghosts[0],
  color: 'RED',
  position: { x: 0, y: 0 },
  maximumAttackDist: 100,
  target: { x: 1, y: 0 },
};

describe('mode debug', () => {
  it('entoure la distance d’attaque et pointille jusqu’à la case visée', () => {
    const { circles, lines, targets, hidden } = debugShapes(layout, { ...frame, ghosts: [ghost] });

    expect(circles).toStrictEqual([{ x: 24, y: 24, radius: 100 }]);
    expect(lines).toStrictEqual([
      {
        color: 0xff0000,
        dashes: [
          [24, 24, 30, 24],
          [36, 24, 42, 24],
          [48, 24, 54, 24],
          [60, 24, 66, 24],
        ],
      },
    ]);
    expect(targets[0]).toMatchObject({ key: `${ghost.name}:target`, image: 'red', x: 72, y: 24, alpha: 0.75 });
    expect(hidden).toStrictEqual([{ x: 96, y: 48 }]);
  });

  it('ne dessine rien pour un fantôme sans distance ni case visée', () => {
    const idle = { ...ghost, maximumAttackDist: 0, target: null };

    const shapes = debugShapes({ ...layout, debugHiddenCells: [] }, { ...frame, ghosts: [idle] });

    expect(shapes).toStrictEqual({ circles: [], lines: [], targets: [], hidden: [] });
  });
});
