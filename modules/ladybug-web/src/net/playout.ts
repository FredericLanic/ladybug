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
 * Le tampon de lecture (en anglais « playout buffer ») : il rend aux images du serveur leur
 * rythme régulier. Par Internet, elles n'arrivent pas toutes les 40 ms pile : une en retard,
 * puis deux collées. Le tampon en garde deux d'avance et les rend une par battement ; les
 * personnages glissent alors sans s'arrêter ni sauter, au prix de 80 ms de retard à l'écran.
 * Aucune horloge ici : l'heure est donnée par l'appelant.
 */
import type { Frame, Layout, ServerMessage } from '../protocol/messages';
import { BEAT_MS } from '../render/motion';

/** Ce qui passe par le tampon : les images, et les labyrinthes pour garder l'ordre. */
export type Paced = Layout | Frame;

/** Vrai pour ce qui passe par le tampon. */
export const isPaced = (message: ServerMessage): message is Paced =>
  message.type === 'layout' || message.type === 'frame';

/** Rend un message, avec l'heure prévue de son affichage (le glissement part de là). */
export type Release = (message: Paced, at?: number) => void;

export interface Playout {
  /** Un message arrive du serveur. */
  push(message: Paced, now: number): void;
  /** Le temps passe : rend les images dont l'heure est venue. */
  tick(now: number): void;
  /** Une autre partie commence : les images de la précédente sont jetées. */
  clear(): void;
  /** L'état du tampon, pour le mode debug. */
  describe(): string;
  /** Le nombre de messages en attente. */
  pending(): number;
}

/** Le nombre d'images attendues avant de commencer à les rendre (80 ms d'avance). */
export const START_DEPTH = 3;

/** Au-delà, l'onglet a dormi ou le réseau a tout lâché d'un coup : on rattrape sans attendre. */
export const MAX_DEPTH = 8;

/** Un battement plus court quand le tampon déborde, plus long quand il se vide. */
const FASTER = 0.9;
const SLOWER = 1.1;

/** Le coup d'œil de l'horloge, en millisecondes : bien plus court qu'un battement. */
const TICK_MS = 4;

/** Le nombre d'arrivées dont on garde l'écart le plus grand (une seconde). */
const GAPS_KEPT = 25;

/** Le battement selon ce qui reste en attente : plus court s'il en reste trop, plus long s'il n'en reste plus. */
function paceFor(left: number): number {
  if (left >= START_DEPTH) {
    return FASTER;
  }
  if (left === 0) {
    return SLOWER;
  }
  return 1;
}

export function createPlayout(release: Release): Playout {
  const queue: Paced[] = [];
  // l'heure prévue de la prochaine image ; null tant que le tampon se remplit
  let nextAt: number | null = null;
  // le temps où la première image en attente est arrivée
  let waitingSince: number | null = null;
  let lastArrival: number | null = null;
  const gaps: number[] = [];

  const frames = () => queue.filter((message) => message.type === 'frame').length;

  /** Les labyrinthes en tête de file passent tout de suite : ils ne prennent pas de battement. */
  const releaseLayouts = (at: number) => {
    while (queue.length > 0 && queue[0].type === 'layout') {
      release(queue.shift()!, at);
    }
  };

  /** Rend l'image de tête à l'heure prévue `at`, puis fixe la suivante selon ce qui reste. */
  const releaseFrame = (at: number) => {
    release(queue.shift()!, at);
    releaseLayouts(at);
    nextAt = at + BEAT_MS * paceFor(frames());
  };

  const recordGap = (now: number) => {
    if (lastArrival !== null) {
      gaps.push(now - lastArrival);
      if (gaps.length > GAPS_KEPT) {
        gaps.shift();
      }
    }
    lastArrival = now;
  };

  const playout: Playout = {
    push(message, now) {
      if (message.type === 'frame') {
        recordGap(now);
      }
      queue.push(message);
      waitingSince ??= now;
      if (frames() > MAX_DEPTH) {
        // trop de retard : tout part maintenant, sauf de quoi rester régulier
        while (frames() > START_DEPTH) {
          releaseLayouts(now);
          release(queue.shift()!, now);
        }
        releaseLayouts(now);
        nextAt = now;
      }
      playout.tick(now);
    },

    tick(now) {
      releaseLayouts(nextAt ?? now);
      if (frames() === 0) {
        waitingSince = null;
        return;
      }
      if (nextAt === null) {
        // le tampon se remplit ; une image seule ne reste pas bloquée pour autant
        if (frames() < START_DEPTH && now - waitingSince! < START_DEPTH * BEAT_MS) {
          return;
        }
        nextAt = now;
      }
      // une image en retard repart de maintenant : glisser depuis le passé ferait un saut
      if (now - nextAt > BEAT_MS) {
        nextAt = now;
      }
      while (frames() > 0 && now >= nextAt) {
        releaseFrame(nextAt);
      }
    },

    clear() {
      queue.length = 0;
      nextAt = null;
      waitingSince = null;
      lastArrival = null;
      gaps.length = 0;
    },

    pending: () => queue.length,

    describe() {
      const worst = gaps.length === 0 ? 0 : Math.round(Math.max(...gaps));
      return `tampon: ${frames()} image(s), pire écart: ${worst} ms`;
    },
  };
  return playout;
}

/** Ce que la page voit du tampon : l'heure y est déjà prise. */
export interface Pacer {
  push(message: Paced): void;
  clear(): void;
  describe(): string;
}

/** Fabrique le tampon de la page, branché sur ce qu'elle fait d'un message. */
export type PacerFactory = (release: Release) => Pacer;

/** Sans tampon : chaque message est rendu dès son arrivée (les tests de la page). */
export const immediatePacer: PacerFactory = (release) => ({
  push: (message) => release(message),
  clear: () => undefined,
  describe: () => '',
});

/**
 * Le tampon et son horloge : un coup d'œil toutes les quelques millisecondes, seulement tant
 * que des messages attendent (rien ne tourne dans les menus).
 */
export function pacerWithClock(
  now: () => number,
  every: (callback: () => void, milliseconds: number) => () => void,
): PacerFactory {
  return (release) => {
    const playout = createPlayout(release);
    let stop: (() => void) | null = null;
    const halt = () => {
      stop?.();
      stop = null;
    };
    const tick = () => {
      playout.tick(now());
      if (playout.pending() === 0) {
        halt();
      }
    };
    return {
      push: (message) => {
        playout.push(message, now());
        if (stop === null && playout.pending() > 0) {
          stop = every(tick, TICK_MS);
        }
      },
      clear: () => {
        playout.clear();
        halt();
      },
      describe: () => playout.describe(),
    };
  };
}
