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
import { describe, expect, it } from 'vitest';

import { setLanguage } from '../i18n/language';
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
  debugHiddenCells: [],
  type: 'layout',
  layoutVersion: 1,
  nbrBlocksByLine: 2,
  nbrLines: 2,
  levelRendering: 'LINES_RENDERING',
  cells: [{ ...empty, teleportation: true }, { ...empty, ghostReviver: true }, empty, empty],
};

const STILL: Poses = { ladybugs: { Cox: 'ladybug' }, flashGrey: true, blinkOff: false, pulse: 0, newLife: null };
const buildScene = (of: Layout, image: Frame, poses = STILL) => sceneOf(of, image, poses);

const reference = sampleFrame('IN_GAME');
const [cox] = reference.ladybugs;
const ghost: Ghost = { ...reference.ghosts[0], position: { x: 48, y: 0 }, direction: { x: 0, y: -1 }, camouflage: false };

function frame(changes: Partial<Frame> = {}): Frame {
  return { ...reference, contents: [], doors: [], revealedCells: [], revealedWalls: [], scoreMessages: [], ghosts: [], ...changes };
}

const names = (of: Frame) => buildScene(layout, of).pictures.map((picture) => picture.image);

describe('scène à dessiner', () => {
  it('pose les décors du labyrinthe', () => {
    const scene = buildScene(layout, frame({ ladybugs: [{ ...cox, status: 'DEAD' }] }));

    expect(scene.dots).toStrictEqual([
      { x: 24, y: 24, radius: 5, color: 0xffffff },
      { x: 72, y: 24, radius: 6.5, color: 0x80ffff },
    ]);
  });

  it('pose l’image de téléportation au sol, sous la gomme de la case', () => {
    const scene = buildScene(
      layout,
      frame({ ladybugs: [], contents: [{ coordinate: { x: 0, y: 0 }, point: true, megaPoint: false, idRefFruit: -1 }] }),
    );

    expect(scene.floor).toStrictEqual([{ key: 'teleportation:0', image: 'teleportation', x: 24, y: 24, quarterTurns: 0 }]);
    expect(scene.pictures).toStrictEqual([]);
    expect(scene.dots).toContainEqual({ x: 24, y: 24, radius: 5.5, color: 0xffc828 });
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
    expect(scene.pictures).toContainEqual({ key: 'fruit:1,0', image: 'pretzel', x: 72, y: 24, quarterTurns: 0 });
    expect(scene.pictures).toContainEqual({ key: 'fruit:0,0', image: 'cherry', x: 24, y: 24, quarterTurns: 0 });
  });

  it.each([
    [{ x: 0, y: -1 }, 0],
    [{ x: 1, y: 0 }, 1],
    [{ x: -1, y: 0 }, -1],
    [{ x: 0, y: 1 }, 2],
  ])('tourne Ladybug vers %o', (viewDirection, quarterTurns) => {
    const ladybug = { ...cox, status: 'NORMAL' as const, position: { x: 0, y: 48 }, viewDirection };

    const scene = buildScene(layout, frame({ ladybugs: [ladybug] }));

    expect(scene.pictures).toContainEqual({ key: 'ladybug:Cox', image: `red/ladybug-${['left', 'up', 'right', 'down'][quarterTurns + 1]}`, x: 24, y: 72, quarterTurns: 0 });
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

    expect(scene.doors.length).toBeGreaterThan(0);
    expect(scene.labels).toStrictEqual([
      { text: '200 pt', x: 72, y: 60, opacity: 0.5, color: 0xffffff },
      { text: 'Bravo', x: 24, y: -24, opacity: 0, color: 0xffffff },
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
    const wall = { ...empty, borderLeft: true, notAccessible: true, coordinate: { x: 0, y: 0 } };
    const of = frame({ revealedCells: [revealed], revealedWalls: [wall] });

    expect(shownCells(layout, of)[3]).toStrictEqual(revealed);
    expect(shownCells(layout, of)[0]).toStrictEqual(wall);
    expect(layout.cells[3]).toBe(empty);
    expect(buildScene(layout, of).dots).toContainEqual({ x: 72, y: 72, radius: 5.5, color: 0xffc828 });
  });

  it('montre l’image de Ladybug demandée, ou rien quand son agonie est finie', () => {
    const alive = frame({ ladybugs: [{ ...cox, status: 'DYING' }] });
    const shown = (pose: Poses['ladybugs'][string]) =>
      buildScene(layout, alive, { ...STILL, ladybugs: { Cox: pose } }).pictures.filter((picture) => picture.key === 'ladybug:Cox');

    expect(shown('ladybugUp7').map((picture) => picture.image)).toStrictEqual([expect.stringMatching(/^red\/ladybugUp7-/)]);
    expect(shown(null)).toStrictEqual([]);
  });

  it('rend sa couleur à un fantôme qui clignote, un temps sur deux', () => {
    const flashing = frame({ ghosts: [{ ...ghost, status: 'FLASH', color: 'RED' }] });
    const body = (flashGrey: boolean) => buildScene(layout, flashing, { ...STILL, flashGrey }).pictures;

    expect(body(true).map((picture) => picture.image)).toContain('grey');
    expect(body(false).map((picture) => picture.image)).toContain('red');
  });

  it('annonce la vie gagnée au-dessus de Ladybug, sur des murs dorés', () => {
    const alive = frame({ ladybugs: [{ ...cox, status: 'NORMAL' }] });
    const scene = buildScene(layout, alive, { ...STILL, newLife: { golden: true, opacity: 0.5, rise: 10 } });

    expect(scene.golden).toBe(true);
    expect(scene.labels).toStrictEqual([
      { text: '+1 LIFE', x: cox.position.x + 24, y: cox.position.y - 10, opacity: 0.5, color: 0xffc424 },
    ]);
  });

  it('ne dessine ni Ladybug ni sa vie gagnée quand elle est hors de la lampe', () => {
    const unseen = frame({ ladybugs: [] });

    const { pictures, labels } = buildScene(layout, unseen, { ...STILL, newLife: { golden: true, opacity: 0.5, rise: 10 } });

    expect(pictures.filter((picture) => picture.key.startsWith('ladybug'))).toStrictEqual([]);
    expect(labels.map((label) => label.text)).not.toContain('+1 LIFE');
  });

  it('dessine chaque Ladybug avec sa couleur et sa pose', () => {
    const two = frame({
      ladybugs: [
        { ...cox, status: 'NORMAL', position: { x: 0, y: 0 } },
        { ...cox, name: 'Pickle', color: 'GREEN', status: 'NORMAL', position: { x: 48, y: 0 } },
      ],
    });

    const { pictures } = buildScene(layout, two, { ...STILL, ladybugs: { Cox: 'ladybug', Pickle: 'ladybugUp3' } });

    expect(pictures.filter((picture) => picture.key.startsWith('ladybug:')).map((picture) => picture.image)).toStrictEqual([
      expect.stringMatching(/^red\/ladybug-/),
      expect.stringMatching(/^green\/ladybugUp3-/),
    ]);
  });

  it('estompe un Ladybug protégé, un temps sur deux, même sous la lampe', () => {
    const shielded = { ...cox, status: 'NORMAL' as const, position: { x: 0, y: 0 }, protectedFromGhosts: true };
    const alphaOf = (of: Frame, blinkOff: boolean) =>
      buildScene(layout, of, { ...STILL, blinkOff }).pictures.find((picture) => picture.key === 'ladybug:Cox')!.alpha;

    expect(alphaOf(frame({ ladybugs: [shielded] }), false)).toBeUndefined();
    expect(alphaOf(frame({ ladybugs: [shielded] }), true)).toBe(0.3);
    expect(alphaOf(frame({ ladybugs: [shielded], litLampMode: true, lamps: [{ x: 0, y: 0 }] }), true)).toBe(0.3);
  });

  it('annonce la vie gagnée dans la langue de la page', () => {
    setLanguage('fr');
    const alive = frame({ ladybugs: [{ ...cox, status: 'NORMAL' }] });

    const scene = buildScene(layout, alive, { ...STILL, newLife: { golden: true, opacity: 1, rise: 0 } });
    setLanguage('en');

    expect(scene.labels.map((label) => label.text)).toStrictEqual(['+1 VIE']);
  });

  it('estompe au bord de la lumière un personnage joué, pas celui qui porte la lampe', () => {
    const edge: Ghost = { ...ghost, name: 'edge', computed: false, position: { x: 160, y: 0 } };
    const lamp = frame({
      litLampMode: true,
      lamps: [{ x: 0, y: 0 }],
      ladybugs: [{ ...cox, status: 'NORMAL', position: { x: 0, y: 0 } }],
      ghosts: [edge],
    });

    const { pictures } = buildScene(layout, lamp, STILL);
    const of = (prefix: string) => pictures.filter((picture) => picture.key.startsWith(prefix));

    expect(of('ladybug').every((picture) => picture.alpha === 1)).toBe(true);
    expect(of('edge:')[0].alpha).toBeGreaterThan(0);
    expect(of('edge:')[0].alpha).toBeLessThan(1);
  });

  it('en mode lampe, cache les fantômes lointains de l’ordinateur et estompe le décor', () => {
    const near: Ghost = { ...ghost, name: 'near', computed: true, position: { x: 96, y: 0 } };
    const far: Ghost = { ...ghost, name: 'far', computed: true, position: { x: 960, y: 0 } };
    const played: Ghost = { ...ghost, name: 'played', computed: false, position: { x: 960, y: 480 } };
    const lamp = frame({
      litLampMode: true,
      lamps: [{ x: 0, y: 0 }, played.position],
      ladybugs: [{ ...cox, status: 'NORMAL', position: { x: 0, y: 0 } }],
      ghosts: [near, far, played],
      contents: [{ coordinate: { x: 20, y: 0 }, point: false, megaPoint: false, idRefFruit: 1 }],
    });

    const { pictures, observers } = buildScene(layout, lamp);
    const of = (prefix: string) => pictures.filter((picture) => picture.key.startsWith(prefix));

    expect(observers).toStrictEqual([{ x: 0, y: 0 }, played.position]);
    expect(of('near:').every((picture) => picture.alpha === 1)).toBe(true);
    expect(of('far:')).toStrictEqual([]);
    expect(of('played:').length).toBeGreaterThan(0);
    expect(of('fruit:')[0].alpha).toBeLessThan(1);
  });
});
