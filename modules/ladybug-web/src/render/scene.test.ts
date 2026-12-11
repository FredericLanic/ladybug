import { describe, expect, it } from 'vitest';

import type { CellShape, Frame, Ghost, Layout } from '../protocol/messages';
import { sampleFrame } from '../testing/sample-frame';
import type { Poses } from './animation';
import { buildScene as sceneOf, shownCells } from './scene';

const empty: CellShape = {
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
  nbrBlocksByLine: 2,
  nbrLines: 2,
  levelRendering: 'LINES_RENDERING',
  cells: [{ ...empty, teleportation: true }, { ...empty, ghostReviver: true }, empty, empty],
};

const STILL: Poses = { ladybug: 'ladybug', flashGrey: true };
const buildScene = (of: Layout, image: Frame, poses = STILL) => sceneOf(of, image, poses);

const reference = sampleFrame('IN_GAME');
const ghost: Ghost = { ...reference.ghosts[0], position: { x: 48, y: 0 }, direction: { x: 0, y: -1 }, camouflage: false };

function frame(changes: Partial<Frame> = {}): Frame {
  return { ...reference, contents: [], doors: [], revealedCells: [], scoreMessages: [], ghosts: [], ...changes };
}

const names = (of: Frame) => buildScene(layout, of).pictures.map((picture) => picture.image);

describe('scène à dessiner', () => {
  it('pose les décors du labyrinthe', () => {
    const scene = buildScene(layout, frame({ ladybug: { ...reference.ladybug, status: 'DEAD' } }));

    expect(scene.dots).toStrictEqual([
      { x: 24, y: 24, radius: 5, color: 0xffffff },
      { x: 72, y: 24, radius: 6.5, color: 0x80ffff },
    ]);
    expect(scene.pictures).toStrictEqual([{ key: 'teleportation:0', image: 'teleportation', x: 24, y: 24, quarterTurns: 0 }]);
  });

  it('montre les gommes, les grosses gommes et les fruits', () => {
    const scene = buildScene(
      layout,
      frame({
        contents: [
          { coordinate: { x: 0, y: 1 }, point: true, megaPoint: false, idRefFruit: -1 },
          { coordinate: { x: 1, y: 1 }, point: true, megaPoint: true, idRefFruit: -1 },
          { coordinate: { x: 1, y: 0 }, point: false, megaPoint: false, idRefFruit: 2 },
          { coordinate: { x: 0, y: 0 }, point: false, megaPoint: false, idRefFruit: 99 },
        ],
      }),
    );

    expect(scene.dots).toContainEqual({ x: 24, y: 72, radius: 5.5, color: 0xffc828 });
    expect(scene.dots).toContainEqual({ x: 72, y: 72, radius: 8, color: 0xffc323 });
    expect(scene.pictures).toContainEqual({ key: 'fruit:1,0', image: 'heart', x: 72, y: 24, quarterTurns: 0 });
    expect(scene.pictures).toContainEqual({ key: 'fruit:0,0', image: 'cherry', x: 24, y: 24, quarterTurns: 0 });
  });

  it.each([
    [{ x: 0, y: -1 }, 0],
    [{ x: 1, y: 0 }, 1],
    [{ x: -1, y: 0 }, -1],
    [{ x: 0, y: 1 }, 2],
  ])('tourne Ladybug vers %o', (viewDirection, quarterTurns) => {
    const ladybug = { ...reference.ladybug, status: 'NORMAL' as const, position: { x: 0, y: 48 }, viewDirection };

    const scene = buildScene(layout, frame({ ladybug }));

    expect(scene.pictures).toContainEqual({ key: 'ladybug', image: 'ladybug', x: 24, y: 72, quarterTurns });
  });

  it('cache Ladybug sur l’écran d’accueil', () => {
    expect(names(frame({ status: 'PROGRAM_PRESENTATION' }))).not.toContain('ladybug');
  });

  it.each([
    ['NORMAL', false, 'red'],
    ['NORMAL', true, 'camouflage'],
    ['SCARED', false, 'grey'],
    ['FLASH', true, 'greyCamouflage'],
  ] as const)('habille un fantôme %s (camouflé : %s)', (status, camouflage, body) => {
    const pictures = names(frame({ ghosts: [{ ...ghost, color: 'RED', status, camouflage }] }));

    expect(pictures.slice(-3)).toStrictEqual([body, 'eyesUp', 'hat']);
  });

  it.each([
    ['CYAN', 'cyan'],
    ['ORANGE', 'orangeGhost'],
    ['PINK', 'pink'],
  ] as const)('prend le corps de la couleur %s', (color, body) => {
    expect(names(frame({ ghosts: [{ ...ghost, color, status: 'NORMAL' }] }))).toContain(body);
  });

  it.each([
    [{ x: -1, y: 0 }, 'eyesLeft'],
    [{ x: 1, y: 0 }, 'eyesRight'],
    [{ x: 0, y: 1 }, 'eyesDown'],
  ] as const)('ne garde que les yeux d’un fantôme mangé qui va vers %o', (direction, eyes) => {
    const pictures = names(frame({ ghosts: [{ ...ghost, status: 'DYING', direction }] }));

    expect(pictures.slice(-2)).toStrictEqual([eyes, 'hat']);
    expect(pictures).not.toContain('red');
  });

  it('montre les portes et les messages de points', () => {
    const scene = buildScene(
      layout,
      frame({
        doors: [{ cell: { x: 1, y: 1 }, openness: 0.25, approached: true }],
        scoreMessages: [
          { position: { x: 48, y: 48 }, value: '200', messageType: 'POINT', progress: 0.5 },
          { position: { x: 0, y: 0 }, value: 'Bravo', messageType: 'STRING', progress: 2 },
        ],
      }),
    );

    expect(scene.doors).toStrictEqual([{ x: 48, y: 48, opacity: 0.75 }]);
    expect(scene.labels).toStrictEqual([
      { text: '200 pt', x: 72, y: 60, opacity: 0.5 },
      { text: 'Bravo', x: 24, y: -24, opacity: 0 },
    ]);
  });

  it('remplace une case déguisée par la vraie quand elle est révélée', () => {
    const revealed = {
      ...empty,
      borderUp: true,
      coordinate: { x: 1, y: 1 },
      point: true,
      megaPoint: false,
      idRefFruit: -1,
    };
    const of = frame({ revealedCells: [revealed] });

    expect(shownCells(layout, of)[3]).toBe(revealed);
    expect(layout.cells[3]).toBe(empty);
    expect(buildScene(layout, of).dots).toContainEqual({ x: 72, y: 72, radius: 5.5, color: 0xffc828 });
  });

  it('montre l’image de Ladybug demandée, ou rien quand son agonie est finie', () => {
    const alive = frame({ ladybug: { ...reference.ladybug, status: 'DYING' } });
    const shown = (ladybug: Poses['ladybug']) =>
      buildScene(layout, alive, { ...STILL, ladybug }).pictures.filter((picture) => picture.key === 'ladybug');

    expect(shown('ladybugUp7').map((picture) => picture.image)).toStrictEqual(['ladybugUp7']);
    expect(shown(null)).toStrictEqual([]);
  });

  it('pose le logo OX sur Ladybug, tourné comme elle, et l’efface avec elle', () => {
    const ladybug = { ...reference.ladybug, status: 'NORMAL' as const, viewDirection: { x: 1, y: 0 } };
    const of = (image: Poses['ladybug']) =>
      buildScene(layout, frame({ ladybug }), { ...STILL, ladybug: image }).pictures.filter((picture) =>
        picture.key.startsWith('ladybug'),
      );

    const [body, logo] = of('ladybug');

    expect(logo).toStrictEqual({ ...body, key: 'ladybug:skin', image: 'ladybugLogo' });
    expect(logo.quarterTurns).toBe(1);
    expect(of(null)).toStrictEqual([]);
  });

  it('rend sa couleur à un fantôme qui clignote, un temps sur deux', () => {
    const flashing = frame({ ghosts: [{ ...ghost, status: 'FLASH', color: 'RED' }] });
    const body = (flashGrey: boolean) => buildScene(layout, flashing, { ...STILL, flashGrey }).pictures;

    expect(body(true).map((picture) => picture.image)).toContain('grey');
    expect(body(false).map((picture) => picture.image)).toContain('red');
  });
});
