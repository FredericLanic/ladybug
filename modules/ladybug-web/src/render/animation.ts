/**
 * Quelle image montrer à cette heure : la bouche de Ladybug, son agonie, le clignotement des
 * fantômes. Les cadences sont celles du jeu de bureau. Aucune horloge ici : l'heure est donnée
 * par l'appelant.
 */
import type { Frame, Ladybug } from '../protocol/messages';
import type { ImageName } from './images';
import { BEAT_MS } from './motion';

/** La durée d'une image animée au bureau (TimerView.PERIOD, trois battements). */
export const POSE_MS = 3 * BEAT_MS;

/** La bouche s'ouvre et se referme (LadybugView). */
const MOUTH: ImageName[] = ['ladybug', 'ladybugUp1', 'ladybugUp2', 'ladybugUp1', 'ladybug'];

/** L'agonie, image par image (LadybugDyingView) ; ensuite Ladybug disparaît. */
const AGONY: ImageName[] = [
  'ladybug',
  'ladybugUp1',
  'ladybugUp2',
  'ladybugUp3',
  'ladybugUp4',
  'ladybugUp5',
  'ladybugUp6',
  'ladybugUp7',
  'ladybugUp8',
  'ladybugUp9',
];

/** Le bureau règle la cadence de l'agonie pour 19 images : elle finit vers la moitié. */
const AGONY_RATE = 19;

export interface Poses {
  /** null : Ladybug n'est plus visible. */
  ladybug: ImageName | null;
  /** Un fantôme qui clignote est gris, sinon dans sa couleur. */
  flashGrey: boolean;
}

/** L'heure du début de l'agonie, null hors agonie. */
export function agonyStart(previous: number | null, frame: Frame, now: number): number | null {
  return frame.ladybug.status === 'DYING' ? (previous ?? now) : null;
}

function agonyImage(elapsed: number, duration: number): ImageName | null {
  const beatsPerImage = Math.floor(Math.floor(duration / BEAT_MS) / AGONY_RATE) + 1;
  return AGONY[Math.floor(elapsed / (beatsPerImage * BEAT_MS))] ?? null;
}

export function posesAt(now: number, ladybug: Ladybug, agonySince: number | null): Poses {
  const step = Math.floor(now / POSE_MS);
  return {
    ladybug:
      agonySince === null ? MOUTH[step % MOUTH.length] : agonyImage(now - agonySince, ladybug.agonyDuration),
    // le bureau commence par la couleur, puis alterne
    flashGrey: step % 2 === 1,
  };
}
