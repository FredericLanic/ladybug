/**
 * Le mode lampe (VisibilityRule et LampVeil du bureau) : le labyrinthe est noir sauf un cercle
 * autour de chaque personnage joué. Le serveur envoie tout : ce voile n'est pas encore un filtre
 * anti-triche (étape W9).
 */
import type { Frame, Position } from '../protocol/messages';
import { BLOCK_SIZE } from './walls';

/** Rayon éclairé : 3,5 cases (Perception.STANDARD), plus la demi-case jusqu'au centre. */
export const LIGHT_RADIUS = 4 * BLOCK_SIZE;
/** Un fantôme de l'ordinateur n'est vu qu'à 4 cases. */
const DETECT_RADIUS = 4 * BLOCK_SIZE;
/** Part du rayon en pleine lumière (maze.theme.lamp-softness : 0,4 de dégradé). */
const CORE = 0.6;

/** Les observateurs (coin haut-gauche), ou null quand tout est visible. */
export function observersOf(frame: Frame): Position[] | null {
  const veiled = frame.status === 'IN_GAME' || frame.status === 'LEVEL_STARTING';
  if (!veiled || !frame.litLampMode) {
    return null;
  }
  return [frame.ladybug.position, ...frame.ghosts.filter((ghost) => !ghost.computed).map((ghost) => ghost.position)];
}

const distance = (a: Position, b: Position) => Math.hypot(a.x - b.x, a.y - b.y);

/** La lumière reçue en un point, de 0 (noir) à 1 : la même que celle du voile. */
export function lightAt(observers: Position[] | null, point: Position): number {
  if (observers === null) {
    return 1;
  }
  let dark = 1;
  for (const observer of observers) {
    const far = distance(observer, point);
    const lit = Math.max(0, Math.min(1, (LIGHT_RADIUS - far) / (LIGHT_RADIUS * (1 - CORE))));
    dark *= 1 - lit;
  }
  return 1 - dark;
}

export function isDetected(observers: Position[] | null, ghost: Position): boolean {
  return observers === null || observers.some((observer) => distance(observer, ghost) <= DETECT_RADIUS);
}

/** Ce qu'on utilise du contexte 2D d'un canvas (les tests en fournissent un faux). */
export type VeilContext = Pick<
  CanvasRenderingContext2D,
  'globalCompositeOperation' | 'fillStyle' | 'fillRect' | 'beginPath' | 'arc' | 'fill' | 'createRadialGradient'
>;

/**
 * Un voile noir percé d'un trou en dégradé autour de chaque observateur.
 *
 * @param centres les centres des observateurs, dans le repère du canvas
 */
export function paintVeil(context: VeilContext, width: number, height: number, centres: Position[]): void {
  context.globalCompositeOperation = 'source-over';
  context.fillStyle = '#000000';
  context.fillRect(0, 0, width, height);
  context.globalCompositeOperation = 'destination-out';
  for (const { x, y } of centres) {
    const hole = context.createRadialGradient(x, y, 0, x, y, LIGHT_RADIUS);
    hole.addColorStop(0, 'rgba(0, 0, 0, 1)');
    hole.addColorStop(CORE, 'rgba(0, 0, 0, 1)');
    hole.addColorStop(1, 'rgba(0, 0, 0, 0)');
    context.fillStyle = hole;
    context.beginPath();
    context.arc(x, y, LIGHT_RADIUS, 0, 2 * Math.PI);
    context.fill();
  }
}
