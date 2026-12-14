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
/** Les images du jeu de bureau, reprises telles quelles (aucune copie dans ce module). */
import eyesDown from '../../../ladybug-desktop/src/main/resources/images/ghosts/eyes/DownEyes.png';
import eyesLeft from '../../../ladybug-desktop/src/main/resources/images/ghosts/eyes/LeftEyes.png';
import eyesRight from '../../../ladybug-desktop/src/main/resources/images/ghosts/eyes/RightEyes.png';
import eyesUp from '../../../ladybug-desktop/src/main/resources/images/ghosts/eyes/UpEyes.png';
import camouflage from '../../../ladybug-desktop/src/main/resources/images/ghosts/color/camouflage.png';
import cyan from '../../../ladybug-desktop/src/main/resources/images/ghosts/color/cyan.png';
import grey from '../../../ladybug-desktop/src/main/resources/images/ghosts/color/grey.png';
import greyCamouflage from '../../../ladybug-desktop/src/main/resources/images/ghosts/color/greyCamouflage.png';
import orangeGhost from '../../../ladybug-desktop/src/main/resources/images/ghosts/color/orange.png';
import pink from '../../../ladybug-desktop/src/main/resources/images/ghosts/color/pink.png';
import red from '../../../ladybug-desktop/src/main/resources/images/ghosts/color/red.png';
import hat from '../../../ladybug-desktop/src/main/resources/images/ghosts/hat/Hat.png';
import apple from '../../../ladybug-desktop/src/main/resources/images/fruits/apple.png';
import banana from '../../../ladybug-desktop/src/main/resources/images/fruits/banana.png';
import cherry from '../../../ladybug-desktop/src/main/resources/images/fruits/cherry.png';
import heart from '../../../ladybug-desktop/src/main/resources/images/fruits/heart.png';
import orange from '../../../ladybug-desktop/src/main/resources/images/fruits/orange.png';
import pear from '../../../ladybug-desktop/src/main/resources/images/fruits/pear.png';
import strawberry from '../../../ladybug-desktop/src/main/resources/images/fruits/strawberry.png';
import teleportation from '../../../ladybug-desktop/src/main/resources/images/Teleportation.png';

const PICTURES = {
  apple,
  banana,
  camouflage,
  cherry,
  cyan,
  eyesDown,
  eyesLeft,
  eyesRight,
  eyesUp,
  grey,
  greyCamouflage,
  hat,
  heart,
  orange,
  orangeGhost,
  pear,
  pink,
  red,
  strawberry,
  teleportation,
};

/**
 * Ladybug, elle, est composée d'avance avec le code du bureau : logo, rotation puis relief. La
 * lumière venant toujours du haut à gauche, il faut une image par position de la bouche et par
 * direction.
 */
export type LadybugPose = 'ladybug' | `ladybugUp${1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9}`;
export type Side = 'up' | 'right' | 'down' | 'left';
type LadybugImage = `${LadybugPose}-${Side}`;

const LADYBUG = Object.fromEntries(
  Object.entries(
    import.meta.glob<string>('../assets/ladybug/*.png', { eager: true, import: 'default' }),
  ).map(([path, url]) => [path.slice(path.lastIndexOf('/') + 1, -'.png'.length), url]),
) as Record<LadybugImage, string>;

export const IMAGES = { ...PICTURES, ...LADYBUG };

export type ImageName = keyof typeof IMAGES;
