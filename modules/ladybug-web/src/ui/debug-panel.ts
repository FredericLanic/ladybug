/** Le panneau du mode debug (PageLeftView) : l'état de chaque personnage, en texte. */
import type { Frame, Position } from '../protocol/messages';

const at = ({ x, y }: Position) => `${Math.round(x)},${Math.round(y)}`;

export function describeDebug(frame: Frame): string {
  const { ladybug, ghosts } = frame;
  return [
    [ladybug.name, `pos: ${at(ladybug.position)}`, `vue: ${at(ladybug.viewDirection)}`, `vitesse: ${ladybug.speedIndex}`],
    ...ghosts.map((ghost) => [
      ghost.name,
      `pos: ${at(ghost.position)}`,
      `état: ${ghost.status}`,
      `vitesse: ${ghost.speedIndex}`,
      `style: ${ghost.moveStyle}`,
    ]),
  ]
    .map((lines) => lines.join('\n  '))
    .join('\n');
}
