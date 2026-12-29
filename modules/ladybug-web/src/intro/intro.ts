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
/** L'intro du studio, jouée devant la page avant le menu. Une touche, un clic ou un toucher la passe. */
import { isOver } from './timeline';

/** Le choix est retenu le temps de l'onglet : recharger la page ne rejoue pas l'intro. */
const KEY = 'ladybug.introSeen';

/** Ce que l'intro demande au navigateur pour savoir si elle doit jouer. */
export interface Visit {
  /** La fin de l'adresse : un lien d'invitation y porte le code de la partie. */
  search: string;
  /** Le stockage peut être interdit (navigation privée) : le demander lève alors une erreur. */
  storage(): Pick<Storage, 'getItem'>;
  prefersReducedMotion(): boolean;
}

/** Une fois par onglet, et jamais pour un invité, attendu dans la salle, ni si l'appareil évite les animations. */
export function shouldPlayIntro(visit: Visit): boolean {
  return !wasSeen(visit) && !new URLSearchParams(visit.search).get('session') && !visit.prefersReducedMotion();
}

function wasSeen({ storage }: Visit): boolean {
  try {
    return storage().getItem(KEY) !== null;
  } catch {
    return false;
  }
}

export function rememberIntro(storage: () => Pick<Storage, 'setItem'>): void {
  try {
    storage().setItem(KEY, 'true');
  } catch {
    // l'intro rejouera au prochain chargement
  }
}

export interface IntroPage {
  /** Ce qui cache la page pendant l'intro. */
  cover: Pick<HTMLElement, 'hidden' | 'addEventListener'>;
  /** La page elle-même, qui ne doit pas répondre tant qu'on ne la voit pas. */
  content: Pick<HTMLElement, 'inert'>;
  keys: Pick<Window, 'addEventListener'>;
  /** Appelle au prochain rafraîchissement de l'écran, avec l'heure en millisecondes. */
  nextFrame(callback: (now: number) => void): void;
}

/**
 * Joue l'intro depuis le début.
 *
 * @param draw     dessine l'intro à cet instant, en millisecondes
 * @param whenOver la suite, appelée une seule fois : à la fin de l'intro, dès qu'on la passe, ou si le dessin échoue
 */
export function playIntro({ cover, content, keys, nextFrame }: IntroPage, draw: (time: number) => void, whenOver: () => void): void {
  let playing = true;
  let keyIsDown = false;
  // la première image fixe le départ : ouverte dans un onglet caché, la page joue l'intro une fois montrée
  let startedAt: number | null = null;

  const finish = () => {
    if (!playing) {
      return;
    }
    playing = false;
    revealPage(cover, content);
    whenOver();
  };

  const showImage = (now: number) => {
    if (!playing) {
      return;
    }
    startedAt ??= now;
    const time = now - startedAt;
    if (isOver(time) || !isDrawn(draw, time)) {
      finish();
    } else {
      nextFrame(showImage);
    }
  };

  content.inert = true;
  // un clic, et non l'appui : sur un téléphone, le clic qui suit irait au bouton du menu juste dessous
  cover.addEventListener('click', finish);
  // au relâchement, mais seulement d'une touche enfoncée ici : pas de celle qui a validé l'adresse de la page
  keys.addEventListener('keydown', (event) => {
    keyIsDown ||= !event.repeat;
  });
  keys.addEventListener('keyup', () => {
    if (keyIsDown) {
      finish();
    }
  });
  nextFrame(showImage);
}

/** Montre la page, à la fin de l'intro ou à sa place. */
export function revealPage(cover: IntroPage['cover'], content: IntroPage['content']): void {
  cover.hidden = true;
  content.inert = false;
}

function isDrawn(draw: (time: number) => void, time: number): boolean {
  try {
    draw(time);
    return true;
  } catch (error) {
    console.warn('L’intro s’arrête', error);
    return false;
  }
}
