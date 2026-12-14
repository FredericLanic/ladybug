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
 * Le glissement des personnages d'une image du serveur à la suivante (interpolation). Le
 * serveur envoie 25 images par seconde, l'écran en affiche 60 : entre deux, on montre une
 * position intermédiaire. L'affichage a donc jusqu'à une image de retard, mais ne devine
 * jamais rien. Aucun dessin ni aucune horloge ici : l'heure est donnée par l'appelant.
 */
import type { Frame, Position } from '../protocol/messages';

/** La durée d'un battement du serveur, en millisecondes (PACE). */
export const BEAT_MS = 40;

/** Le plus grand pas d'un personnage en un battement, en pixels (VALID_SPEEDS). Au-delà, il a sauté. */
export const MAX_STEP = 12;

/** La clé d'un Ladybug : aucun nom de fantôme ne contient « : ». */
const ladybugKey = (name: string) => `ladybug:${name}`;

export interface Motion {
  /** La dernière image reçue : c'est vers elle qu'on glisse. */
  target: Frame;
  /** D'où part chaque personnage, par nom. */
  from: Map<string, Position>;
  /** L'heure d'arrivée de l'image. */
  since: number;
}

function positions(frame: Frame): Map<string, Position> {
  return new Map([
    ...frame.ladybugs.map((ladybug): [string, Position] => [ladybugKey(ladybug.name), ladybug.position]),
    ...frame.ghosts.map((ghost): [string, Position] => [ghost.name, ghost.position]),
  ]);
}

/** Nouveau labyrinthe, nouveau niveau ou nouvel écran : rien ne glisse de l'un à l'autre. */
function sameScene(previous: Frame, next: Frame): boolean {
  return (
    previous.layoutVersion === next.layoutVersion &&
    previous.numLevel === next.numLevel &&
    previous.status === next.status
  );
}

/** Le glissement qui commence à l'arrivée de l'image `next`. */
export function startMotion(previous: Motion | null, next: Frame, now: number): Motion {
  const targets = positions(next);
  const from = new Map(targets);
  if (previous && sameScene(previous.target, next)) {
    const received = positions(previous.target);
    // on repart de ce qui est à l'écran : une image arrivée en avance ne fait pas de saccade
    const shown = positions(frameAt(previous, now));
    for (const [name, target] of targets) {
      const last = received.get(name);
      // téléportation, réapparition ou sortie d'une zone cachée : saut net
      if (last && Math.max(Math.abs(target.x - last.x), Math.abs(target.y - last.y)) <= MAX_STEP) {
        from.set(name, shown.get(name)!);
      }
    }
  }
  return { target: next, from, since: now };
}

export function isMoving(motion: Motion, now: number): boolean {
  return now - motion.since < BEAT_MS;
}

/** L'image à montrer à cette heure : les personnages sont entre leur départ et leur arrivée. */
export function frameAt(motion: Motion, now: number): Frame {
  const done = Math.min(1, (now - motion.since) / BEAT_MS);
  const between = (name: string, to: Position): Position => {
    const start = motion.from.get(name)!;
    return { x: start.x + (to.x - start.x) * done, y: start.y + (to.y - start.y) * done };
  };
  const { ladybugs, ghosts, lamps } = motion.target;
  const targets = [...positions(motion.target)];
  // une lampe glisse avec le personnage qui la porte
  const carried = (lamp: Position) => {
    const bearer = targets.find(([, at]) => at.x === lamp.x && at.y === lamp.y);
    return bearer ? between(bearer[0], lamp) : lamp;
  };
  return {
    ...motion.target,
    ladybugs: ladybugs.map((ladybug) => ({ ...ladybug, position: between(ladybugKey(ladybug.name), ladybug.position) })),
    ghosts: ghosts.map((ghost) => ({ ...ghost, position: between(ghost.name, ghost.position) })),
    lamps: lamps.map(carried),
  };
}
