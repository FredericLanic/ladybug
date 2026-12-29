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
/** Dessine l'intro du studio à un instant donné, à la taille de l'écran. */
import { type ImageName, type LadybugPose, type Side } from '../render/images';
import { createLogo } from './logo';
import { distanceInLogo, type Pose, poseAt } from './run';
import { darkness } from './timeline';
import { createTrail } from './trail';

/** La partie du dessin toujours visible, en unités du logo, et son centre. */
const STAGE = { width: 1000, height: 735, centerX: 512, centerY: 523 };

/** De combien Ladybug s'élargit et se tasse en retombant. */
const FLATTENING = 0.25;
/** Le liseré blanc autour de Ladybug : bleu foncé, elle se perdrait sur le noir du K. */
const HALO = 3;
/** La bouche qui s'ouvre et se ferme, celle de la poursuite du menu. */
const MOUTH: LadybugPose[] = ['ladybug', 'ladybugUp1', 'ladybugUp2', 'ladybugUp1'];
const SIDES: Side[] = ['up', 'right', 'down', 'left'];
/** Au-delà, un écran de téléphone demanderait plus de pixels sans que l'œil voie la différence. */
const MAX_PIXEL_RATIO = 2;

type Picture = Pick<HTMLImageElement, 'complete' | 'naturalWidth'>;
type Canvas = Pick<HTMLCanvasElement, 'width' | 'height' | 'clientWidth' | 'clientHeight'>;

const imageOf = (mouth: number, side: Side): ImageName => `blue/${MOUTH[mouth]}-${side}`;

/**
 * Prépare le dessin ; le résultat dessine l'intro à un instant donné.
 *
 * @param pixelRatio le nombre de pixels de l'écran par pixel de la page
 * @param load       charge une image du jeu ; toutes sont demandées tout de suite, Ladybug entrant vite en scène
 */
export function createScene(
  canvas: Canvas,
  pen: CanvasRenderingContext2D,
  pixelRatio: () => number,
  load: (name: ImageName) => Picture,
): (time: number) => void {
  const pictures = new Map(
    MOUTH.flatMap((_, mouth) => SIDES.map((side) => imageOf(mouth, side))).map((name) => [name, load(name)]),
  );
  const drawTrail = createTrail();
  const drawLogo = createLogo();

  /** Suit la taille de l'écran : un téléphone peut tourner pendant l'intro. */
  const fitTheScreen = () => {
    const ratio = Math.min(MAX_PIXEL_RATIO, pixelRatio());
    const width = Math.round(canvas.clientWidth * ratio);
    const height = Math.round(canvas.clientHeight * ratio);
    if (canvas.width !== width || canvas.height !== height) {
      canvas.width = width;
      canvas.height = height;
    }
  };

  const fillScreen = (color: string) => {
    pen.fillStyle = color;
    pen.fillRect(0, 0, canvas.width, canvas.height);
  };

  const placeStage = () => {
    const scale = Math.min(canvas.width / STAGE.width, canvas.height / STAGE.height);
    pen.translate(canvas.width / 2, canvas.height / 2);
    pen.scale(scale, scale);
    pen.translate(-STAGE.centerX, -STAGE.centerY);
  };

  const drawLadybug = ({ x, y, radius, heading, mouth, flattening }: Pose) => {
    const picture = pictures.get(imageOf(mouth, heading));
    // une image pas encore reçue, ou perdue, ne doit pas arrêter l'intro
    if (!picture?.complete || picture.naturalWidth === 0) {
      return;
    }
    const halfWidth = radius * (1 + FLATTENING * flattening);
    const halfHeight = radius * (1 - FLATTENING * flattening);
    pen.fillStyle = '#fff';
    pen.beginPath();
    pen.ellipse(x, y, halfWidth + HALO, halfHeight + HALO, 0, 0, 2 * Math.PI);
    pen.fill();
    pen.drawImage(picture as HTMLImageElement, x - halfWidth, y - halfHeight, 2 * halfWidth, 2 * halfHeight);
  };

  return (time) => {
    fitTheScreen();
    fillScreen('#fff');
    pen.save();
    placeStage();
    drawTrail(pen, distanceInLogo(time));
    drawLogo(pen, time);
    const pose = poseAt(time);
    if (pose !== undefined) {
      drawLadybug(pose);
    }
    pen.restore();
    fillScreen(`rgba(0, 0, 0, ${darkness(time)})`);
  };
}
