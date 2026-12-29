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
/** Les textes de la page. */
import type { NoticeCode, RejectionReason } from '../protocol/messages';

/** Ce que la page annonce sous le menu : un refus du serveur, ou un échec du navigateur. */
export type Notice = RejectionReason | NoticeCode | 'COPY_FAILED';

/**
 * Chaque texte avec ses deux langues : l'anglais puis le français. Une seule table évite de
 * répéter les clés, et le type interdit d'oublier une langue.
 * « {0} » est remplacé par la valeur donnée avec la clé.
 */
export const TEXTS = {
  UNREADABLE_MESSAGE: ['Unreadable message', 'Message illisible'],
  HELLO_EXPECTED: ['Greeting expected', 'Bonjour attendu'],
  HELLO_ALREADY_RECEIVED: ['Greeting already received', 'Bonjour déjà reçu'],
  OUTDATED_PAGE: ['Outdated page: reload it', 'Page périmée : recharge-la'],
  SERVER_FULL: ['Server full', 'Serveur complet'],
  PLAYER_COUNT_REFUSED: ['Number of players refused', 'Nombre de joueurs refusé'],
  CONFIRMATION_REFUSED: ['Confirmation refused', 'Confirmation refusée'],
  START_IMPOSSIBLE: ['The game cannot start', 'Impossible de lancer la partie'],
  SETTINGS_REFUSED: ['Settings refused', 'Réglages refusés'],
  CHARACTER_UNAVAILABLE: ['Character unavailable', 'Personnage indisponible'],
  LADYBUG_COUNT_REFUSED: ['Number of Ladybugs refused', 'Nombre de Ladybug refusé'],
  GHOST_TAKEN_OVER: [
    'No life left: the computer takes over your ghost. Catch a Ladybug to get it back!',
    'Plus de vie : l’ordinateur reprend ton fantôme. Attrape un Ladybug pour le récupérer !',
  ],
  GHOST_RETURNED: ['Your ghost is back with a life: you are in control again!', 'Ton fantôme a regagné une vie : tu reprends la main !'],
  UNKNOWN_SESSION: ['Unknown session', 'Session inconnue'],
  COPY_FAILED: [
    'Copy failed: select the text yourself.',
    'Copie impossible : sélectionne le texte à la main.',
  ],

  multiplayer: ['Multiplayer', 'Multijoueur'],
  settings: ['Settings', 'Paramètres'],
  credits: ['Credits', 'Crédits'],
  quit: ['Leave', 'Quitter'],
  solo: ['Solo', 'Solo'],
  playAgain: ['Play again', 'Rejouer'],
  players: ['Players', 'Joueurs'],
  create: ['Create', 'Créer'],
  code: ['Code', 'Code'],
  join: ['Join', 'Rejoindre'],
  sessionCode: ['Session code', 'Code de la session'],
  invitation: ['Invitation', 'Invitation'],
  copyCode: ['Copy the code', 'Copier le code'],
  copyLink: ['Copy the invitation link', 'Copier le lien d’invitation'],
  playerCount: ['Number of players', 'Nombre de joueurs'],
  ladybugCount: ['Number of Ladybugs', 'Nombre de Ladybug'],
  BLUE: ['Blue', 'Bleu'],
  RED: ['Red', 'Rouge'],
  GREEN: ['Green', 'Vert'],
  PURPLE: ['Purple', 'Violet'],
  character: ['Character', 'Personnage'],
  ready: ['Ready', 'Prêt'],
  change: ['Change', 'Changer'],
  start: ['Start', 'Lancer'],
  litLamp: ['Lamp mode (multiplayer)', 'Mode lampe (multijoueur)'],
  startLevel: ['Starting level', 'Niveau de départ'],
  language: ['Language', 'Langue'],
  author: ['Game and images: Frédéric Lanic.', 'Jeu et images : Frédéric Lanic.'],
  licence: ['GPL v3 licence.', 'Licence GPL v3.'],
  sourceCode: ['Source code on GitHub', 'Code source sur GitHub'],
  soundLicence: ['Sounds and music: CC0 licence (public domain).', 'Sons et musiques : licence CC0 (domaine public).'],
  level: ['Level', 'Niveau'],
  score: ['Score', 'Score'],
  lives: ['Lives', 'Vies'],
  lifeCount: ['{0} lives', '{0} vies'],
  newLife: ['+1 LIFE', '+1 VIE'],
  lost: ['Connection lost', 'Connexion perdue'],
  quitGame: ['Leave the game?', 'Quitter la partie ?'],
  yes: ['Yes', 'Oui'],
  no: ['No', 'Non'],
  padHelp: ['Gamepad', 'Manette'],
  padMenu: ['In the menu', 'Au menu'],
  padSelect: ['D-pad or left stick: select', 'Croix ou stick gauche : choisir'],
  padConfirm: ['A: confirm', 'A : valider'],
  padBack: ['B: back', 'B : revenir'],
  padStart: ['≡: start the game', '≡ : lancer la partie'],
  padGame: ['In game', 'En jeu'],
  padMove: ['Sticks: move', 'Sticks : se déplacer'],
  padQuit: ['⧉: leave the game', '⧉ : quitter la partie'],
  padSound: ['D-pad up: sound on or off', 'Croix vers le haut : couper ou remettre le son'],
  choose: ['Choose…', 'Choisir…'],
  watch: ['Watch', 'Regarder'],
  countdown: ['Ready?', 'Prêt ?'],
  nextLevel: ['Next level', 'Prochain niveau'],
  getReady: ['Get ready', 'Prépare-toi'],
  gameOver: ['Game over', 'Fin du jeu'],
  endOfLevel: ['End of level {0}', 'Fin du niveau {0}'],
  victory: ['Victory!', 'Victoire !'],
  spectator: ['Spectator', 'Spectateur'],
  playerReady: ['{0} ✅ ready', '{0} ✅ prêt'],
  playerNotReady: ['{0} ⏳ not ready', '{0} ⏳ pas prêt'],
  enteringRoom: ['Entering the room…', 'Entrée dans la salle…'],
  organizerChooses: [
    'The host chooses the number of players.',
    'L’organisateur choisit le nombre de joueurs.',
  ],
  noLadybug: ['Nobody plays Ladybug.', 'Personne ne joue Ladybug.'],
  connecting: ['Connecting to the server…', 'Connexion au serveur…'],
  mute: ['Mute', 'Couper le son'],
  unmute: ['Unmute', 'Remettre le son'],
  drawingFailed: ['The game could not be drawn: {0}', 'Le dessin du jeu n’a pas pu démarrer : {0}'],
} satisfies Record<string, readonly [english: string, french: string]>;

export type Key = keyof typeof TEXTS;
