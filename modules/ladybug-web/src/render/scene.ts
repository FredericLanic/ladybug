/**
 * Ce qu'il y a à dessiner à un battement, d'après le labyrinthe et l'image de la partie.
 * Aucun dessin ici : stage.ts met cette liste à l'écran.
 */
import type { CellContent, CellShape, Frame, GameStatus, Ghost, Layout, Position } from '../protocol/messages';
import type { Poses } from './animation';
import type { ImageName } from './images';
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
}

export interface Door {
  x: number;
  y: number;
  opacity: number;
}

export interface Label {
  text: string;
  x: number;
  y: number;
  opacity: number;
}

export interface Scene {
  dots: Dot[];
  doors: Door[];
  pictures: Picture[];
  labels: Label[];
}

/** Les couleurs et les tailles du bureau (PointSprites, ladybug.properties). */
const GUM = { radius: 5.5, color: 0xffc828 };
const MEGA_GUM = { radius: 8, color: 0xffc323 };
const REVIVER = { radius: 6.5, color: 0x80ffff };
const TELEPORTATION = { radius: 5, color: 0xffffff };

/** Les numéros des fruits, comme dans Fruits.java ; -1 : pas de fruit. */
const FRUITS: ImageName[] = ['cherry', 'cherry', 'heart', 'orange', 'strawberry', 'apple', 'pear', 'banana'];
const NO_FRUIT = -1;

/** Les écrans où le bureau ne dessine pas Ladybug. */
const WITHOUT_LADYBUG: GameStatus[] = [
  'PROGRAM_START',
  'PROGRAM_STARTING',
  'PROGRAM_PRESENTATION_START',
  'PROGRAM_PRESENTATION',
  'PROGRAM_ASK_KEEP_PREVIOUS_GAME_LEVEL',
  'PROGRAM_LOBBY',
  'GAME_STARTING',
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

/** Le labyrinthe déguisé, corrigé par les vraies cases des zones révélées. */
export function shownCells(layout: Layout, frame: Frame): CellShape[] {
  const cells = [...layout.cells];
  for (const revealed of frame.revealedCells) {
    cells[revealed.coordinate.y * layout.nbrBlocksByLine + revealed.coordinate.x] = revealed;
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

function bodyOf(ghost: Ghost, flashGrey: boolean): ImageName {
  if (ghost.status === 'SCARED' || (ghost.status === 'FLASH' && flashGrey)) {
    return ghost.camouflage ? 'greyCamouflage' : 'grey';
  }
  if (ghost.camouflage) {
    return 'camouflage';
  }
  // « orange » est le fruit
  return ({ CYAN: 'cyan', ORANGE: 'orangeGhost', PINK: 'pink', RED: 'red' } as const)[ghost.color];
}

/** Corps, yeux et chapeau ; d'un fantôme mangé il ne reste que les yeux (et le chapeau). */
function ghostPictures(ghost: Ghost, flashGrey: boolean): Picture[] {
  const place = { ...middle(ghost.position), quarterTurns: 0 };
  const parts: ImageName[] =
    ghost.status === 'DYING' ? [eyesOf(ghost.direction), 'hat'] : [bodyOf(ghost, flashGrey), eyesOf(ghost.direction), 'hat'];
  const keys = parts.length === 2 ? ['eyes', 'hat'] : ['body', 'eyes', 'hat'];
  return parts.map((image, index) => ({ key: `${ghost.name}:${keys[index]}`, image, ...place }));
}

function ladybugPictures(frame: Frame, image: ImageName | null): Picture[] {
  const { ladybug, status } = frame;
  if (image === null || ladybug.status === 'DEAD' || WITHOUT_LADYBUG.includes(status)) {
    return [];
  }
  const { x, y } = ladybug.viewDirection;
  // l'image regarde vers le haut
  const quarterTurns = x > 0 ? 1 : x < 0 ? -1 : y > 0 ? 2 : 0;
  const place = { ...middle(ladybug.position), quarterTurns };
  // le logo OX, posé par-dessus et tourné avec elle (réglage ladybug.skin du bureau, actif d'origine)
  return [
    { key: 'ladybug', image, ...place },
    { key: 'ladybug:skin', image: 'ladybugLogo', ...place },
  ];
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

export function buildScene(layout: Layout, frame: Frame, poses: Poses): Scene {
  const contents = [...frame.contents, ...frame.revealedCells];
  const dots: Dot[] = [];
  const pictures: Picture[] = [];
  shownCells(layout, frame).forEach((cell, index) => {
    const block = { x: index % layout.nbrBlocksByLine, y: Math.floor(index / layout.nbrBlocksByLine) };
    if (cell.teleportation) {
      dots.push({ ...centre(block), ...TELEPORTATION });
      pictures.push({ key: `teleportation:${index}`, image: 'teleportation', ...centre(block), quarterTurns: 0 });
    }
    if (cell.ghostReviver) {
      dots.push({ ...centre(block), ...REVIVER });
    }
  });
  dots.push(...contentDots(contents));
  pictures.push(
    ...fruitPictures(contents),
    ...ladybugPictures(frame, poses.ladybug),
    ...frame.ghosts.flatMap((ghost) => ghostPictures(ghost, poses.flashGrey)),
  );
  return {
    dots,
    // une porte est d'autant plus visible qu'elle est fermée
    doors: frame.doors.map((door) => ({
      x: door.cell.x * BLOCK_SIZE,
      y: door.cell.y * BLOCK_SIZE,
      opacity: 1 - door.openness,
    })),
    pictures,
    labels: frame.scoreMessages.map((message) => ({
      text: message.messageType === 'POINT' ? `${message.value} pt` : message.value,
      x: message.position.x + BLOCK_SIZE / 2,
      y: message.position.y + BLOCK_SIZE / 2 - message.progress * MESSAGE_RISE,
      opacity: Math.max(0, Math.min(1, 1 - message.progress)),
    })),
  };
}
