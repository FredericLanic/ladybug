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

import type { Frame, Layout } from '../protocol/messages';
import { applications, Assets, Graphics, Sprite, Text, type Container } from '../testing/fake-pixi';
import { fakeCanvas } from '../testing/fake-canvas';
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
  debugHiddenCells: [{ x: 2, y: 1 }],
};

const frame: Frame = {
  ...sampleFrame('IN_GAME'),
  layoutVersion: 1,
  revealedCells: [],
  revealedWalls: [],
  // dans l'image de référence, Ladybug est morte : on ne la verrait pas
  ladybugs: [{ ...sampleFrame('IN_GAME').ladybugs[0], status: 'NORMAL', position: { x: 0, y: 0 } }],
  doors: [{ cell: { x: 1, y: 0 }, openness: 0, approached: false }],
  scoreMessages: [{ position: { x: 0, y: 0 }, value: '10', messageType: 'POINT', progress: 0 }],
};

function setUp() {
  const setProperty = vi.fn();
  const host = { appendChild: vi.fn(), parentElement: { style: { setProperty } } };
  const failed = vi.fn();
  const clock = { now: 0 };
  const canvases: ReturnType<typeof fakeCanvas>[] = [];
  const screen = createStage(
    host as unknown as HTMLElement,
    failed,
    () => clock.now,
    () => {
      canvases.push(fakeCanvas());
      return canvases.at(-1) as unknown as HTMLCanvasElement;
    },
  );
  const app = () => applications.at(-1)!;
  const shown = () => vi.waitFor(() => expect(host.appendChild).toHaveBeenCalled());
  /** Les deux calques posés sur la scène : les murs, puis ce qui bouge. */
  const layers = () => app().stage.children[0].children as unknown as Container[];
  return { screen, failed, app, shown, layers, clock, canvases, setProperty };
}

describe('dessin', () => {
  afterEach(() => {
    applications.length = 0;
    vi.restoreAllMocks();
  });

  it('pose l’image de téléportation au sol, sous le calque des points', async () => {
    const { screen, app, shown, layers } = setUp();

    screen.draw({ ...layout, cells: [{ ...cell, teleportation: true }, ...layout.cells.slice(1)] });
    screen.draw(frame);
    await shown();
    app().tick();

    const [floor, flat] = layers()[1].children as unknown as [Container, Graphics];
    expect(floor.children).toHaveLength(1);
    expect(flat).toBeInstanceOf(Graphics);
  });

  it('garde ce qui arrive avant la fin du chargement, puis le dessine', async () => {
    const { screen, app, shown, layers } = setUp();

    screen.draw(layout);
    screen.draw(frame);
    await shown();
    app().tick();

    expect(app().size).toStrictEqual({ width: 160, height: 112 });
    const [walls, moving] = layers();
    const tube = walls.children[0].children as unknown as Graphics[];
    expect(tube).toHaveLength(4);
    expect(tube[0].calls.map(([name]) => name)).toEqual(expect.arrayContaining(['moveTo', 'lineTo', 'arc', 'stroke']));
    const [, flat, , pictures, labels] = moving.children as unknown as [Container, Graphics, Container, Container, Container];
    expect(flat.calls.map(([name]) => name)).toEqual(expect.arrayContaining(['moveTo', 'stroke', 'circle']));
    expect(pictures.sortableChildren).toBe(true);
    expect(pictures.children.length).toBeGreaterThan(0);
    expect(pictures.children.every((child) => child instanceof Sprite)).toBe(true);
    expect(labels.children.map((text) => (text as Text).text)).toStrictEqual(['10 pt']);
  });

  it('ne refait les murs que si le labyrinthe change', async () => {
    const { screen, app, shown, layers, setProperty } = setUp();
    await shown();
    const draw = (message: Layout | Frame) => {
      screen.draw(message);
      app().tick();
    };

    draw(layout);
    draw(frame);
    const walls = layers()[0].children[0];
    draw(frame);

    expect(app().resizes).toBe(1);
    expect(layers()[0].children[0]).toBe(walls);
    // les mesures partent avec le dessin : la largeur avec la marge de 8 de chaque côté, la hauteur des cases seules
    expect(setProperty.mock.calls).toStrictEqual([
      ['--maze-points', String(layout.nbrBlocksByLine * 48 + 16)],
      ['--maze-height', String(layout.nbrLines * 48)],
    ]);

    const revealed = { ...cell, coordinate: { x: 0, y: 0 }, point: false, megaPoint: false, idRefFruit: -1 };
    draw({ ...frame, revealedCells: [revealed] });

    expect(app().resizes).toBe(2);
    expect(walls.destroyed).toBe(true);

    draw(layout);

    expect(app().resizes).toBe(3);
  });

  it('ne dessine que si quelque chose est arrivé depuis le dernier tour', async () => {
    const { screen, app, shown, layers } = setUp();
    await shown();
    screen.draw(layout);
    screen.draw(frame);
    const flat = () => layers()[1].children[1] as unknown as Graphics;

    expect(flat()).toBeDefined();
    expect(flat().calls).toStrictEqual([]);

    app().tick();
    const clear = vi.spyOn(flat(), 'clear');
    app().tick();

    expect(clear).not.toHaveBeenCalled();
  });

  it('fait glisser Ladybug entre deux images, sans refaire les pastilles', async () => {
    const { screen, app, shown, layers, clock } = setUp();
    await shown();
    const at = (x: number) => ({ ...frame, ladybugs: [{ ...frame.ladybugs[0], position: { x, y: 0 } }] });
    screen.draw(layout);
    screen.draw(at(0));
    app().tick();
    const [, flat, , pictures] = layers()[1].children as unknown as [Container, Graphics, Container, Container];
    const ladybug = pictures.children.find((sprite) => sprite.position.x === 24 && sprite.position.y === 24)!;

    screen.draw(at(8));
    app().tick();
    const clear = vi.spyOn(flat, 'clear');
    clock.now = 20;
    app().tick();

    expect(ladybug.position.x).toBe(28);
    expect(clear).not.toHaveBeenCalled();

    clock.now = 60;
    app().tick();

    expect(ladybug.position.x).toBe(32);
    const set = vi.spyOn(ladybug.position, 'set');
    app().tick();
    expect(set).not.toHaveBeenCalled();
  });

  it('fait partir le glissement de l’heure prévue par le tampon, pas de l’heure du dessin', async () => {
    const { screen, app, shown, layers, clock } = setUp();
    await shown();
    const at = (x: number) => ({ ...frame, ladybugs: [{ ...frame.ladybugs[0], position: { x, y: 0 } }] });
    screen.draw(layout);
    screen.draw(at(0), 0);
    app().tick();
    const [, , , pictures] = layers()[1].children as unknown as [Container, Graphics, Container, Container];
    const ladybug = pictures.children.find((sprite) => sprite.position.x === 24 && sprite.position.y === 24)!;

    // prévue à 40, rendue avec 10 ms de retard : le glissement est déjà au quart
    clock.now = 50;
    screen.draw(at(8), 40);
    app().tick();

    expect(ladybug.position.x).toBe(26);
  });

  it('garde les images et les textes d’un dessin à l’autre', async () => {
    const { screen, app, shown, layers } = setUp();
    await shown();
    const draw = (message: Layout | Frame) => {
      screen.draw(message);
      app().tick();
    };
    draw(layout);
    draw(frame);
    const [, , , pictures, labels] = layers()[1].children as unknown as [Container, Graphics, Container, Container, Container];
    const before = [...pictures.children];
    const [text] = labels.children;

    // plus d'une case d'un coup : saut net, sans glissement
    draw({ ...frame, ladybugs: [{ ...frame.ladybugs[0], position: { x: 48, y: 0 } }] });

    expect(pictures.children).toStrictEqual(before);
    expect(labels.children).toStrictEqual([text]);
    expect(before.some((sprite) => sprite.position.x === 72)).toBe(true);

    draw({ ...frame, ghosts: [], scoreMessages: [] });

    const gone = before.filter((sprite) => sprite.destroyed);
    expect(gone.length).toBeGreaterThan(0);
    expect(pictures.children.some((sprite) => gone.includes(sprite))).toBe(false);
    expect(text.destroyed).toBe(true);
    expect(labels.children).toHaveLength(0);
  });

  it('attend le labyrinthe qui correspond à l’image reçue', async () => {
    const { screen, app, shown } = setUp();
    await shown();

    screen.draw(layout);
    screen.draw({ ...frame, layoutVersion: 2 });

    expect(app().resizes).toBe(0);
  });

  it('force le lecteur d’images, et signale une image illisible', async () => {
    const load = vi.spyOn(Assets, 'load').mockResolvedValue(null);

    const { failed } = setUp();

    await vi.waitFor(() => expect(failed).toHaveBeenCalledWith(expect.stringContaining('image illisible')));
    expect(load).toHaveBeenCalledWith(expect.objectContaining({ parser: 'texture' }));
  });

  it('dit pourquoi le dessin n’a pas démarré', async () => {
    vi.spyOn(Assets, 'load').mockRejectedValue(new Error('image absente'));

    const { failed } = setUp();

    await vi.waitFor(() => expect(failed).toHaveBeenCalledWith(expect.stringContaining('image absente')));
  });

  it('dore les murs après une vie gagnée, puis leur rend leur bleu', async () => {
    const { screen, app, shown, layers, clock } = setUp();
    await shown();
    const colour = () => {
      const tube = layers()[0].children[0].children as unknown as Graphics[];
      return (tube[1].calls.find(([name]) => name === 'stroke')![1] as { color: number }).color;
    };
    screen.draw(layout);
    screen.draw({ ...frame, team: [{ ...frame.team[0], newLife: true }] });
    app().tick();
    const golden = colour();

    clock.now = 2000;
    screen.draw(frame);
    app().tick();

    expect(colour()).toBe(0x2121ff);
    expect(golden).not.toBe(0x2121ff);
  });

  it('pose le voile du mode lampe, le repeint, puis l’enlève', async () => {
    const { screen, app, shown, layers, canvases } = setUp();
    await shown();
    const draw = (message: Layout | Frame) => {
      screen.draw(message);
      app().tick();
    };
    const veil = () => (layers()[1].children[2] as unknown as Container).children as unknown as Sprite[];

    draw(layout);
    draw(frame);
    expect(canvases).toHaveLength(0);

    draw({ ...frame, litLampMode: true, lamps: [{ x: 0, y: 0 }] });
    draw({ ...frame, litLampMode: true, lamps: [{ x: 0, y: 0 }] });

    expect(canvases).toHaveLength(1);
    expect(canvases[0]).toMatchObject({ width: 160, height: 112 });
    expect(canvases[0].context.fills).toHaveLength(2);
    expect(veil()[0].visible).toBe(true);

    draw(frame);
    expect(veil()[0].visible).toBe(false);

    // un labyrinthe plus grand : un nouveau canvas remplace l'ancien
    draw({ ...layout, layoutVersion: 2, nbrBlocksByLine: 4, cells: Array.from({ length: 8 }, () => cell) });
    draw({ ...frame, layoutVersion: 2, litLampMode: true, lamps: [{ x: 0, y: 0 }] });

    expect(canvases).toHaveLength(2);
    expect(veil()).toHaveLength(1);
  });

  it('dessine les repères du mode debug, puis les retire', async () => {
    const { screen, app, shown, layers } = setUp();
    await shown();
    const ghost = { ...frame.ghosts[0], maximumAttackDist: 50, target: { x: 1, y: 1 } };
    screen.draw(layout);
    screen.draw({ ...frame, ghosts: [ghost] });
    app().tick();
    const [, , , , , overlay, targets] = layers()[1].children as unknown as [
      Container,
      Graphics,
      Container,
      Container,
      Container,
      Graphics,
      Container,
    ];
    expect(overlay.calls).toStrictEqual([]);

    screen.setDebug(true);
    app().tick();

    expect(overlay.calls.map(([name]) => name)).toEqual(expect.arrayContaining(['rect', 'circle', 'lineTo']));
    expect(targets.children).toHaveLength(1);

    screen.setDebug(false);
    app().tick();

    expect(overlay.calls).toStrictEqual([]);
    expect(targets.children).toHaveLength(0);
  });
});
