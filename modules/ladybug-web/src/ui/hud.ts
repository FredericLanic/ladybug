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
/** Le bandeau de la partie, sous le labyrinthe : le niveau, le score et les vies. */
import { isLaunched, type Session } from '../game/session';
import { t } from '../i18n/language';
import type { GhostLives, TeamMember } from '../protocol/messages';
import { colorFolder, type ImageName } from '../render/images';
import { portraitOf } from './portrait';

/** Au-delà, les vies s'écrivent : leur nombre, puis un seul rond. */
const SHOWN_LIVES = 5;

export interface HudElements {
  hud: Pick<HTMLElement, 'hidden'>;
  hudLevel: Pick<HTMLElement, 'textContent'>;
  hudScore: Pick<HTMLElement, 'textContent'>;
  /** Le nombre de vies, écrit quand il y en a trop pour les montrer une à une. */
  livesCount: Pick<HTMLElement, 'textContent'>;
  lives: Pick<HTMLElement, 'replaceChildren' | 'ariaLabel'>;
  newLife(): Node;
  newPortrait(layers: ImageName[]): Node;
}

export function showHud(elements: HudElements, session: Session): void {
  elements.hud.hidden = !isLaunched(session);
  elements.hudLevel.textContent = String(session.numLevel);
  elements.hudScore.textContent = String(session.score);
  showLives(elements, session.team, session.ghostLives);
}

// seuls les Ladybug dont les vies comptent, puis les fantômes des joueurs
function showLives(elements: HudElements, members: TeamMember[], ghosts: GhostLives[]): void {
  const team = members.filter((member) => member.countsLives);
  if (team.length > 1) {
    showTeamLives(elements, team, ghosts);
  } else {
    showSingleLives(elements, team[0]?.leftLifes ?? 0, ghosts);
  }
}

/** À plusieurs Ladybug : chacun son image et son nombre de vies. */
function showTeamLives(elements: HudElements, team: TeamMember[], ghosts: GhostLives[]): void {
  elements.livesCount.textContent = '';
  elements.lives.ariaLabel = [
    ...team.map((member) => `${member.name} : ${t('lifeCount', member.leftLifes)}`),
    ...ghostLabels(ghosts),
  ].join(', ');
  elements.lives.replaceChildren(
    ...team.flatMap((member) => [
      elements.newPortrait([`${colorFolder(member.color)}/ladybug-right`]),
      String(member.leftLifes),
    ]),
    ...ghostEntries(elements, ghosts),
  );
}

/** Un seul Ladybug : un rond par vie. */
function showSingleLives(elements: HudElements, lifes: number, ghosts: GhostLives[]): void {
  const many = lifes > SHOWN_LIVES;
  elements.livesCount.textContent = many ? String(lifes) : '';
  elements.lives.ariaLabel = [t('lifeCount', lifes), ...ghostLabels(ghosts)].join(', ');
  elements.lives.replaceChildren(
    ...Array.from({ length: many ? 1 : lifes }, () => elements.newLife()),
    ...ghostEntries(elements, ghosts),
  );
}

const ghostLabels = (ghosts: GhostLives[]) => ghosts.map((ghost) => `${ghost.name} : ${t('lifeCount', ghost.leftLifes)}`);

/** L'image de chaque fantôme, suivie de son nombre de vies. */
const ghostEntries = (elements: HudElements, ghosts: GhostLives[]) =>
  ghosts.flatMap((ghost) => [
    elements.newPortrait(portraitOf(ghost.name, { [ghost.name]: ghost.color })),
    String(ghost.leftLifes),
  ]);
