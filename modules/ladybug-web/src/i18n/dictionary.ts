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
/** Les textes de la page. L'anglais est la référence : le français en reprend toutes les clés. */
import type { RejectionReason } from '../protocol/messages';

/** Ce que la page annonce sous le menu : un refus du serveur, ou un échec du navigateur. */
export type Notice = RejectionReason | 'COPY_FAILED';

/** « {0} » est remplacé par la valeur donnée avec la clé. */
export const EN = {
  UNREADABLE_MESSAGE: 'Unreadable message',
  HELLO_EXPECTED: 'Greeting expected',
  HELLO_ALREADY_RECEIVED: 'Greeting already received',
  OUTDATED_PAGE: 'Outdated page: reload it',
  SERVER_FULL: 'Server full',
  PLAYER_COUNT_REFUSED: 'Number of players refused',
  CONFIRMATION_REFUSED: 'Confirmation refused',
  START_IMPOSSIBLE: 'The game cannot start',
  SETTINGS_REFUSED: 'Settings refused',
  CHARACTER_UNAVAILABLE: 'Character unavailable',
  UNKNOWN_SESSION: 'Unknown session',
  COPY_FAILED: 'Copy failed: select the text yourself.',

  multiplayer: 'Multiplayer',
  settings: 'Settings',
  credits: 'Credits',
  quit: 'Leave',
  solo: 'Solo',
  playAgain: 'Play again',
  players: 'Players',
  create: 'Create',
  code: 'Code',
  join: 'Join',
  sessionCode: 'Session code',
  invitation: 'Invitation',
  copyCode: 'Copy the code',
  copyLink: 'Copy the invitation link',
  playerCount: 'Number of players',
  character: 'Character',
  ready: 'Ready',
  change: 'Change',
  start: 'Start',
  litLamp: 'Lamp mode (multiplayer)',
  startLevel: 'Starting level',
  language: 'Language',
  author: 'Game and images: Frédéric Lanic.',
  licence: 'GPL v3 licence.',
  level: 'Level',
  score: 'Score',
  lives: 'Lives',
  lifeCount: '{0} lives',
  lost: 'Connection lost',
  quitGame: 'Leave the game?',
  yes: 'Yes',
  no: 'No',
  choose: 'Choose…',
  watch: 'Watch',
  countdown: 'Ready?',
  spectator: 'Spectator',
  playerReady: '{0} ✅ ready',
  playerNotReady: '{0} ⏳ not ready',
  enteringRoom: 'Entering the room…',
  organizerChooses: 'The host chooses the number of players.',
  noLadybug: 'Nobody plays Ladybug.',
  connecting: 'Connecting to the server…',
  mute: 'Mute',
  unmute: 'Unmute',
  drawingFailed: 'The game could not be drawn: {0}',
};

export type Key = keyof typeof EN;

export const FR: Record<Key, string> = {
  UNREADABLE_MESSAGE: 'Message illisible',
  HELLO_EXPECTED: 'Bonjour attendu',
  HELLO_ALREADY_RECEIVED: 'Bonjour déjà reçu',
  OUTDATED_PAGE: 'Page périmée : recharge-la',
  SERVER_FULL: 'Serveur complet',
  PLAYER_COUNT_REFUSED: 'Nombre de joueurs refusé',
  CONFIRMATION_REFUSED: 'Confirmation refusée',
  START_IMPOSSIBLE: 'Impossible de lancer la partie',
  SETTINGS_REFUSED: 'Réglages refusés',
  CHARACTER_UNAVAILABLE: 'Personnage indisponible',
  UNKNOWN_SESSION: 'Session inconnue',
  COPY_FAILED: 'Copie impossible : sélectionne le texte à la main.',

  multiplayer: 'Multijoueur',
  settings: 'Paramètres',
  credits: 'Crédits',
  quit: 'Quitter',
  solo: 'Solo',
  playAgain: 'Rejouer',
  players: 'Joueurs',
  create: 'Créer',
  code: 'Code',
  join: 'Rejoindre',
  sessionCode: 'Code de la session',
  invitation: 'Invitation',
  copyCode: 'Copier le code',
  copyLink: 'Copier le lien d’invitation',
  playerCount: 'Nombre de joueurs',
  character: 'Personnage',
  ready: 'Prêt',
  change: 'Changer',
  start: 'Lancer',
  litLamp: 'Mode lampe (multijoueur)',
  startLevel: 'Niveau de départ',
  language: 'Langue',
  author: 'Jeu et images : Frédéric Lanic.',
  licence: 'Licence GPL v3.',
  level: 'Niveau',
  score: 'Score',
  lives: 'Vies',
  lifeCount: '{0} vies',
  lost: 'Connexion perdue',
  quitGame: 'Quitter la partie ?',
  yes: 'Oui',
  no: 'Non',
  choose: 'Choisir…',
  watch: 'Regarder',
  countdown: 'Prêt ?',
  spectator: 'Spectateur',
  playerReady: '{0} ✅ prêt',
  playerNotReady: '{0} ⏳ pas prêt',
  enteringRoom: 'Entrée dans la salle…',
  organizerChooses: 'L’organisateur choisit le nombre de joueurs.',
  noLadybug: 'Personne ne joue Ladybug.',
  connecting: 'Connexion au serveur…',
  mute: 'Couper le son',
  unmute: 'Remettre le son',
  drawingFailed: 'Le dessin du jeu n’a pas pu démarrer : {0}',
};
