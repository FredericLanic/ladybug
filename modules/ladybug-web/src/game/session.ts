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
/** Ce que la page sait de la partie, mis à jour à chaque message du serveur. */
import type { GameStatus, GhostLives, LobbyState, OpeningStep, ServerMessage, TeamMember } from '../protocol/messages';
import type { Notice } from '../i18n/dictionary';
import { t } from '../i18n/language';
import type { GhostColors } from '../ui/portrait';

/** La partie commune, sa partie solo, ou une session à plusieurs. */
export type Place = 'shared' | 'solo' | 'session';

export interface Session {
  connected: boolean;
  /** La liaison avec le serveur est coupée. */
  lost: boolean;
  playerName: string | null;
  status: GameStatus | null;
  numLevel: number;
  score: number;
  /** Ce qu'il faut écrire au départ de la partie. */
  opening: OpeningStep;
  /** Les vies et l'état de chaque Ladybug de la partie. */
  team: TeamMember[];
  /** Les vies de chaque fantôme de la partie. */
  ghostLives: GhostLives[];
  /** La salle d'attente. */
  lobby: LobbyState | null;
  /** La couleur de chaque fantôme déjà vu, pour son image dans la salle. */
  ghostColors: GhostColors;
  /** Le dernier refus du serveur, ou l'échec d'une copie. */
  notice: Notice | '';
  /** La partie où se trouve ce navigateur. */
  place: Place;
  /** Le changement de partie demandé, en attente de la réponse du serveur. */
  requested: Place | null;
  /** Le code de la session ; vide hors session. */
  code: string;
  /** Le code tapé pour rejoindre une session, en attente de la réponse. */
  requestedCode: string;
  /** La partie de ce navigateur a commencé. */
  played: boolean;
}

export const NEW_SESSION: Session = {
  connected: false,
  lost: false,
  playerName: null,
  status: null,
  numLevel: 0,
  score: 0,
  opening: 'NONE',
  team: [],
  ghostLives: [],
  lobby: null,
  ghostColors: {},
  notice: '',
  place: 'shared',
  requested: null,
  code: '',
  requestedCode: '',
  played: false,
};

/** Un changement de partie est demandé au serveur ; `code` : la session à rejoindre. */
export function request(session: Session, place: Place, code = ''): Session {
  return { ...session, requested: place, requestedCode: code, notice: '' };
}

/** Ce que la page sait après ce message ; la session d'avant n'est pas modifiée. */
export function receive(session: Session, message: ServerMessage): Session {
  switch (message.type) {
    // un accueil ouvre une partie : rien ne reste de la précédente, sauf les couleurs connues
    case 'welcome':
      return {
        ...NEW_SESSION,
        connected: true,
        playerName: message.playerName,
        ghostColors: session.ghostColors,
        place: session.requested ?? 'shared',
        code: session.requestedCode,
      };
    // le code d'une session créée ; il arrive après son accueil
    case 'sessionCreated':
      return { ...session, code: message.code };
    case 'notice':
      return { ...session, notice: message.code };
    case 'rejected':
      return { ...session, notice: message.reason, requested: null };
    case 'lobby':
      return { ...session, lobby: message, notice: '' };
    case 'frame':
      return {
        ...session,
        status: message.status,
        numLevel: message.numLevel,
        score: message.score,
        opening: message.opening,
        team: message.team,
        ghostLives: message.ghostLives,
        // une dernière image de l'ancienne partie peut suivre l'accueil, avant la nouvelle salle
        played: session.played || (message.status === 'IN_GAME' && session.lobby !== null),
        ghostColors: {
          ...session.ghostColors,
          ...Object.fromEntries(message.ghosts.map((ghost) => [ghost.name, ghost.color])),
        },
      };
    default:
      return session;
  }
}

/** La liaison est coupée : plus rien à attendre du serveur. */
export function disconnected(session: Session): Session {
  // le message de la perte remplace le dernier refus
  return { ...session, connected: false, lost: true, notice: '' };
}

/** La salle d'attente s'affiche sur l'écran de présentation du jeu. */
export function isWaiting(session: Session): boolean {
  return session.connected && session.status === 'PROGRAM_PRESENTATION';
}

/** Une partie est en cours : les flèches sont envoyées au serveur. */
export function isPlaying(session: Session): boolean {
  return session.connected && session.status === 'IN_GAME';
}

/** De la première image après la présentation jusqu'au retour à celle-ci. */
export function isLaunched(session: Session): boolean {
  return session.status !== null && session.status !== 'PROGRAM_PRESENTATION';
}

/** La partie solo est finie : le serveur est revenu à l'écran de présentation. */
export function isOver(session: Session): boolean {
  return session.place === 'solo' && session.played && isWaiting(session);
}

/** Ce navigateur est le premier arrivé : il règle la salle. */
export function isOrganizer(session: Session): boolean {
  return session.lobby?.players.some((player) => player.organizer && player.name === session.playerName) ?? false;
}

/** Le personnage de ce navigateur ; vide s'il regarde. */
export function myCharacter(session: Session): string {
  return session.lobby?.players.find((player) => player.name === session.playerName)?.character ?? '';
}

/** Ce navigateur a confirmé son personnage. */
export function isReady(session: Session): boolean {
  return session.lobby?.players.some((player) => player.ready && player.name === session.playerName) ?? false;
}

/** Une ligne par autre personne présente : ce navigateur a ses propres boutons. */
export function listOthers(session: Session): { character: string | null; text: string }[] {
  return (session.lobby?.players ?? [])
    .filter((player) => player.name !== session.playerName)
    .map((player) => {
      if (player.character === null) {
        return { character: null, text: t('spectator') };
      }
      const text = t(player.ready ? 'playerReady' : 'playerNotReady', player.character);
      return { character: player.character, text };
    });
}

/** Seulement ce que les boutons ne disent pas déjà. */
function describeWaiting(session: Session): string {
  const lobby = session.lobby;
  if (lobby === null) {
    return t('enteringRoom');
  }
  if (lobby.expectedPlayers === 0) {
    return isOrganizer(session) ? '' : t('organizerChooses');
  }
  const ladybugs = lobby.ladybugs.map((seat) => seat.name);
  if (!lobby.players.some((player) => player.character !== null && ladybugs.includes(player.character))) {
    return t('noLadybug');
  }
  return '';
}

/** La phrase sous le menu : la connexion ou la salle d'attente ; pendant la partie, rien. */
export function describeSession(session: Session): string {
  if (session.playerName === null) {
    return t('connecting');
  }
  if (isWaiting(session)) {
    // en solo, le décompte suffit ; la partie commune ne fait que présenter le jeu
    return session.place === 'session' ? describeWaiting(session) : '';
  }
  // partie lancée : le bandeau sous le labyrinthe dit tout
  return '';
}
