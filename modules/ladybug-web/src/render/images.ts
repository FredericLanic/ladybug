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
import ladybug from '../../../ladybug-desktop/src/main/resources/images/ladybug/color/blue/upFull.png';
import ladybugUp1 from '../../../ladybug-desktop/src/main/resources/images/ladybug/color/blue/up1.png';
import ladybugUp2 from '../../../ladybug-desktop/src/main/resources/images/ladybug/color/blue/up2.png';
import ladybugUp3 from '../../../ladybug-desktop/src/main/resources/images/ladybug/color/blue/up3.png';
import ladybugUp4 from '../../../ladybug-desktop/src/main/resources/images/ladybug/color/blue/up4.png';
import ladybugUp5 from '../../../ladybug-desktop/src/main/resources/images/ladybug/color/blue/up5.png';
import ladybugUp6 from '../../../ladybug-desktop/src/main/resources/images/ladybug/color/blue/up6.png';
import ladybugUp7 from '../../../ladybug-desktop/src/main/resources/images/ladybug/color/blue/up7.png';
import ladybugUp8 from '../../../ladybug-desktop/src/main/resources/images/ladybug/color/blue/up8.png';
import ladybugUp9 from '../../../ladybug-desktop/src/main/resources/images/ladybug/color/blue/up9.png';
import apple from '../../../ladybug-desktop/src/main/resources/images/fruits/apple.png';
import banana from '../../../ladybug-desktop/src/main/resources/images/fruits/banana.png';
import cherry from '../../../ladybug-desktop/src/main/resources/images/fruits/cherry.png';
import heart from '../../../ladybug-desktop/src/main/resources/images/fruits/heart.png';
import orange from '../../../ladybug-desktop/src/main/resources/images/fruits/orange.png';
import ladybugLogo from '../../../ladybug-desktop/src/main/resources/images/ladybug/skin/OXiane/OXup.gif';
import pear from '../../../ladybug-desktop/src/main/resources/images/fruits/pear.png';
import strawberry from '../../../ladybug-desktop/src/main/resources/images/fruits/strawberry.png';
import teleportation from '../../../ladybug-desktop/src/main/resources/images/Teleportation.png';

export const IMAGES = {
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
  ladybug,
  ladybugLogo,
  ladybugUp1,
  ladybugUp2,
  ladybugUp3,
  ladybugUp4,
  ladybugUp5,
  ladybugUp6,
  ladybugUp7,
  ladybugUp8,
  ladybugUp9,
  orange,
  orangeGhost,
  pear,
  pink,
  red,
  strawberry,
  teleportation,
};

export type ImageName = keyof typeof IMAGES;
