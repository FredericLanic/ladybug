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
/**
 * Ce qu'il y a à dessiner à un battement, d'après le labyrinthe et l'image de la partie.
 * Aucun dessin ici : stage.ts met cette liste à l'écran.
 */
import type { CellContent, CellShape, Frame, GameStatus, Ghost, Layout, Position } from '../protocol/messages';
import type { Poses } from './animation';
import { doorFaces, type DoorFace } from './doors';
import { t } from '../i18n/language';
import { NEW_LIFE_GOLD } from './gold';
import { colorFolder, type ImageName, type Side } from './images';
import { isDetected, lightAt, observersOf } from './lamp';
import { BLOCK_SIZE } from './walls';

export interface Dot {
  x: number;
  y: number;
  radius: number;
  color: number;
}

export interface Picture {
  /** Qui est dessiné : la même clé d'une image du serveur à la suivante. */
  key: string;
  image: ImageName;
  /** Le centre de l'image, en pixels du labyrinthe. */
  x: number;
  y: number;
  /** En quarts de tour, dans le sens des aiguilles d'une montre. */
  quarterTurns: number;
  /** En mode lampe, moins de 1 hors du cercle de lumière. */
  alpha?: number;
  /** Réduite ou agrandie (mode debug). */
  scale?: number;
}

export interface Label {
  text: string;
  x: number;
  y: number;
  opacity: number;
  color: number;
}

export interface Scene {
  /** Les images posées au sol, sous les points : la gomme d'une case reste visible. */
  floor: Picture[];
  dots: Dot[];
  doors: DoorFace[];
  /** Les observateurs du mode lampe (coin haut-gauche), null quand tout est visible. */
  observers: Position[] | null;
  /** Les murs dorés de la vie gagnée. */
  golden: boolean;
  pictures: Picture[];
  labels: Label[];
}

/** Les couleurs et les tailles du bureau (PointSprites, ladybug.properties). */
const GUM = { radius: 5.5, color: 0xffc828 };
const MEGA_GUM = { radius: 8, color: 0xffc323 };
const REVIVER = { radius: 6.5, color: 0x80ffff };
const TELEPORTATION = { radius: 5, color: 0xffffff };

/** Les numéros des fruits, comme dans Fruits.java ; -1 : pas de fruit. */
const FRUITS: ImageName[] = ['cherry', 'cherry', 'pretzel', 'orange', 'strawberry', 'apple', 'pear', 'banana'];
const NO_FRUIT = -1;

/** Les écrans où le bureau ne dessine pas Ladybug. */
const WITHOUT_LADYBUG: GameStatus[] = [
  'PROGRAM_START',
  'PROGRAM_STARTING',
  'PROGRAM_PRESENTATION_START',
  'PROGRAM_PRESENTATION',
  'PROGRAM_ASK_KEEP_PREVIOUS_GAME_LEVEL',
  'PROGRAM_LOBBY',
  'GAME_ENDING',
  'GAME_END',
  'GAME_WON',
  'GAME_WINNING',
  'LEVEL_ENDING',
];

/** La montée d'un message de points pendant son affichage, en pixels. */
const MESSAGE_RISE = 24;

/** Les coordonnées d'une case, en cases, et son centre en pixels. */
const centre = (block: Position) => ({
  x: block.x * BLOCK_SIZE + BLOCK_SIZE / 2,
  y: block.y * BLOCK_SIZE + BLOCK_SIZE / 2,
});

/** Les images des personnages font 46 pixels, posées à 1 pixel du coin de la case. */
const middle = (position: Position) => ({ x: position.x + BLOCK_SIZE / 2, y: position.y + BLOCK_SIZE / 2 });

/** Le labyrinthe déguisé, corrigé par les vraies cases des zones révélées et de leur entourage. */
export function shownCells(layout: Layout, frame: Frame): CellShape[] {
  const cells = [...layout.cells];
  for (const real of [...frame.revealedWalls, ...frame.revealedCells]) {
    const index = real.coordinate.y * layout.nbrBlocksByLine + real.coordinate.x;
    cells[index] = { ...cells[index], ...real };
  }
  return cells;
}

function eyesOf(direction: Position): ImageName {
  if (direction.x < 0) {
    return 'eyesLeft';
  }
  if (direction.y > 0) {
    return 'eyesDown';
  }
  return direction.y < 0 ? 'eyesUp' : 'eyesRight';
}

/** L'image de chaque fantôme ; « orange » est le fruit. */
export const GHOST_BODIES = { CYAN: 'cyan', ORANGE: 'orangeGhost', PINK: 'pink', RED: 'red' } as const;

function bodyOf(ghost: Ghost, flashGrey: boolean): ImageName {
  if (ghost.status === 'SCARED' || (ghost.status === 'FLASH' && flashGrey)) {
    return ghost.camouflage ? 'greyCamouflage' : 'grey';
  }
  if (ghost.camouflage) {
    return 'camouflage';
  }
  return GHOST_BODIES[ghost.color];
}

/** Corps, yeux et chapeau ; d'un fantôme mangé il ne reste que les yeux (et le chapeau). */
function ghostPictures(ghost: Ghost, flashGrey: boolean): Picture[] {
  const place = { ...middle(ghost.position), quarterTurns: 0 };
  const parts: ImageName[] =
    ghost.status === 'DYING' ? [eyesOf(ghost.direction), 'hat'] : [bodyOf(ghost, flashGrey), eyesOf(ghost.direction), 'hat'];
  const keys = parts.length === 2 ? ['eyes', 'hat'] : ['body', 'eyes', 'hat'];
  return parts.map((image, index) => ({ key: `${ghost.name}:${keys[index]}`, image, ...place }));
}

/** La transparence d'un Ladybug protégé, au temps estompé de son clignotement. */
const PROTECTED_ALPHA = 0.3;

/** Le côté vers lequel regarde un Ladybug : la droite et la gauche d'abord, le haut par défaut. */
function sideOf({ x, y }: Position): Side {
  if (x !== 0) {
    return x > 0 ? 'right' : 'left';
  }
  return y > 0 ? 'down' : 'up';
}

function ladybugPictures(frame: Frame, poses: Poses['ladybugs'], blinkOff: boolean): Picture[] {
  if (WITHOUT_LADYBUG.includes(frame.status)) {
    return [];
  }
  return frame.ladybugs.flatMap((ladybug) => {
    const pose = poses[ladybug.name];
    if (!pose || ladybug.status === 'DEAD') {
      return [];
    }
    const side = sideOf(ladybug.viewDirection);
    // l'image est déjà tournée : la tourner ici ferait tourner aussi sa lumière
    const picture: Picture = {
      key: `ladybug:${ladybug.name}`,
      image: `${colorFolder(ladybug.color)}/${pose}-${side}`,
      ...middle(ladybug.position),
      quarterTurns: 0,
    };
    return [ladybug.protectedFromGhosts && blinkOff ? { ...picture, alpha: PROTECTED_ALPHA } : picture];
  });
}

function contentDots(contents: CellContent[]): Dot[] {
  return contents
    .filter((content) => content.point)
    .map((content) => ({ ...centre(content.coordinate), ...(content.megaPoint ? MEGA_GUM : GUM) }));
}

function fruitPictures(contents: CellContent[]): Picture[] {
  return contents
    .filter((content) => content.idRefFruit !== NO_FRUIT)
    .map((content) => ({
      key: `fruit:${content.coordinate.x},${content.coordinate.y}`,
      image: FRUITS[content.idRefFruit] ?? 'cherry',
      ...centre(content.coordinate),
      quarterTurns: 0,
    }));
}

/** La vie gagnée, au-dessus de chaque Ladybug en jeu qu'on voit. */
function newLifeLabels(frame: Frame, newLife: Poses['newLife']): Label[] {
  if (newLife === null) {
    return [];
  }
  return frame.ladybugs
    .filter((ladybug) => ladybug.status !== 'DEAD')
    .map(({ position: { x, y } }) => ({
      text: t('newLife'),
      x: x + BLOCK_SIZE / 2,
      y: y - newLife.rise,
      opacity: newLife.opacity,
      color: NEW_LIFE_GOLD,
    }));
}

/** En mode lampe, ce qui est posé sur le labyrinthe reçoit la même lumière que lui. */
function lit(pictures: Picture[], observers: Position[] | null): Picture[] {
  return observers === null
    ? pictures
    : pictures.map((picture) => ({
        ...picture,
        alpha: lightAt(observers, { x: picture.x - BLOCK_SIZE / 2, y: picture.y - BLOCK_SIZE / 2 }) * (picture.alpha ?? 1),
      }));
}

/** Un fantôme n'est vu que de près, et s'estompe au bord de la lumière. */
function seenGhosts(frame: Frame, observers: Position[] | null, flashGrey: boolean): Picture[] {
  return frame.ghosts.flatMap((ghost) =>
    isDetected(observers, ghost.position) ? lit(ghostPictures(ghost, flashGrey), observers) : [],
  );
}

export function buildScene(layout: Layout, frame: Frame, poses: Poses): Scene {
  const contents = [...frame.contents, ...frame.revealedCells];
  const cells = shownCells(layout, frame);
  const observers = observersOf(frame);
  const dots: Dot[] = [];
  const floor: Picture[] = [];
  cells.forEach((cell, index) => {
    const block = { x: index % layout.nbrBlocksByLine, y: Math.floor(index / layout.nbrBlocksByLine) };
    if (cell.teleportation) {
      dots.push({ ...centre(block), ...TELEPORTATION });
      floor.push({ key: `teleportation:${index}`, image: 'teleportation', ...centre(block), quarterTurns: 0 });
    }
    if (cell.ghostReviver) {
      dots.push({ ...centre(block), ...REVIVER });
    }
  });
  dots.push(...contentDots(contents));
  return {
    // sans la lumière du mode lampe : le voile, au-dessus du sol, l'assombrit déjà
    floor,
    dots,
    doors: doorFaces(cells, layout.nbrBlocksByLine, layout.nbrLines, frame.doors, poses.pulse),
    observers,
    golden: poses.newLife?.golden ?? false,
    pictures: [
      ...lit(fruitPictures(contents), observers),
      ...lit(ladybugPictures(frame, poses.ladybugs, poses.blinkOff), observers),
      ...seenGhosts(frame, observers, poses.flashGrey),
    ],
    labels: [
      ...frame.scoreMessages.map((message) => ({
        text: message.messageType === 'POINT' ? `${message.value} pt` : message.value,
        x: message.position.x + BLOCK_SIZE / 2,
        y: message.position.y + BLOCK_SIZE / 2 - message.progress * MESSAGE_RISE,
        opacity: Math.max(0, Math.min(1, 1 - message.progress)),
        color: 0xffffff,
      })),
      ...newLifeLabels(frame, poses.newLife),
    ],
  };
}
