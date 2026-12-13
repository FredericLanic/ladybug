/** L'image d'un personnage dans la salle : les mêmes images que dans le niveau, superposées. */
import type { GhostColor } from '../protocol/messages';
import type { ImageName } from '../render/images';
import { GHOST_BODIES } from '../render/scene';

export type GhostColors = Record<string, GhostColor>;

/** Les images à empiler ; aucune tant que la couleur du fantôme n'est pas connue. */
export function portraitOf(character: string, colors: GhostColors): ImageName[] {
  if (character === 'Ladybug') {
    return ['ladybug', 'ladybugLogo'];
  }
  const color = colors[character];
  return color === undefined ? [] : [GHOST_BODIES[color], 'eyesRight', 'hat'];
}
