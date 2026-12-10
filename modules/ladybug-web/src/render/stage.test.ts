import { afterEach, describe, expect, it, vi } from 'vitest';

import type { Frame, Layout } from '../protocol/messages';
import { applications, Assets, Graphics, Sprite, Text, type Container } from '../testing/fake-pixi';
import { sampleFrame } from '../testing/sample-frame';
import { createStage } from './stage';

vi.mock('pixi.js', () => import('../testing/fake-pixi'));

const cell = {
  borderLeft: false,
  borderUp: false,
  borderRight: false,
  borderDown: false,
  notAccessible: false,
  ghostReviver: false,
  teleportation: false,
};

const layout: Layout = {
  type: 'layout',
  layoutVersion: 1,
  nbrBlocksByLine: 3,
  nbrLines: 2,
  levelRendering: 'LINES_RENDERING',
  cells: Array.from({ length: 6 }, () => cell),
};

const frame: Frame = {
  ...sampleFrame('IN_GAME'),
  layoutVersion: 1,
  revealedCells: [],
  doors: [{ cell: { x: 1, y: 0 }, openness: 0, approached: false }],
  scoreMessages: [{ position: { x: 0, y: 0 }, value: '10', messageType: 'POINT', progress: 0 }],
};

function setUp() {
  const host = { appendChild: vi.fn() };
  const failed = vi.fn();
  const screen = createStage(host as unknown as HTMLElement, failed);
  const app = () => applications.at(-1)!;
  const shown = () => vi.waitFor(() => expect(host.appendChild).toHaveBeenCalled());
  /** Les deux calques posés sur la scène : les murs, puis ce qui bouge. */
  const layers = () => app().stage.children[0].children as unknown as Container[];
  return { screen, failed, app, shown, layers };
}

describe('dessin', () => {
  afterEach(() => {
    applications.length = 0;
    vi.restoreAllMocks();
  });

  it('garde ce qui arrive avant la fin du chargement, puis le dessine', async () => {
    const { screen, app, shown, layers } = setUp();

    screen.draw(layout);
    screen.draw(frame);
    await shown();

    expect(app().size).toStrictEqual({ width: 160, height: 112 });
    const [walls, moving] = layers();
    const tube = walls.children[0].children as unknown as Graphics[];
    expect(tube).toHaveLength(4);
    expect(tube[0].calls.map(([name]) => name)).toEqual(expect.arrayContaining(['moveTo', 'lineTo', 'arc', 'stroke']));
    const [flat, ...others] = moving.children as unknown as [Graphics, ...Container[]];
    expect(flat.calls.map(([name]) => name)).toEqual(expect.arrayContaining(['rect', 'circle']));
    expect(others.filter((child) => child instanceof Sprite).length).toBeGreaterThan(0);
    expect(others.filter((child) => child instanceof Text).map((text) => (text as Text).text)).toStrictEqual(['10 pt']);
  });

  it('ne refait les murs que si le labyrinthe change', async () => {
    const { screen, app, shown, layers } = setUp();
    await shown();

    screen.draw(layout);
    screen.draw(frame);
    const walls = layers()[0].children[0];
    const [first] = layers()[1].children;
    screen.draw(frame);

    expect(app().resizes).toBe(1);
    expect(layers()[0].children[0]).toBe(walls);
    expect(first.destroyed).toBe(true);

    const revealed = { ...cell, coordinate: { x: 0, y: 0 }, point: false, megaPoint: false, idRefFruit: -1 };
    screen.draw({ ...frame, revealedCells: [revealed] });

    expect(app().resizes).toBe(2);
    expect(walls.destroyed).toBe(true);

    screen.draw(layout);

    expect(app().resizes).toBe(3);
  });

  it('attend le labyrinthe qui correspond à l’image reçue', async () => {
    const { screen, app, shown } = setUp();
    await shown();

    screen.draw(layout);
    screen.draw({ ...frame, layoutVersion: 2 });

    expect(app().resizes).toBe(0);
  });

  it('dit pourquoi le dessin n’a pas démarré', async () => {
    vi.spyOn(Assets, 'load').mockRejectedValue(new Error('image absente'));

    const { failed } = setUp();

    await vi.waitFor(() => expect(failed).toHaveBeenCalledWith(expect.stringContaining('image absente')));
  });
});
