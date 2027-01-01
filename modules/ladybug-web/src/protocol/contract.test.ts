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
 * Contrat avec le serveur : des messages écrits avec les types TypeScript doivent être égaux
 * au fichier de référence du Java. Un champ en trop ou oublié est signalé par la compilation
 * (tsc), un écart avec le Java par ce test.
 */
import { describe, expect, it } from 'vitest';

import contract from '../../../ladybug-protocol/src/test/resources/protocol/contract-v13.json';
import {
  GAME_STATUSES,
  GHOST_COLORS,
  LADYBUG_COLORS,
  GHOST_STATUSES,
  LADYBUG_STATUSES,
  LEVEL_RENDERINGS,
  MESSAGE_TYPES,
  MOVE_DIRECTIONS,
  NOTICE_CODES,
  MOVE_STYLES,
  PROTOCOL_VERSION,
  OPENING_STEPS,
  SOUNDS,
  type ClientMessage,
  type Frame,
  type ServerMessage,
} from './messages';

const client: ClientMessage[] = [
  { type: 'hello', protocolVersion: PROTOCOL_VERSION },
  { type: 'move', direction: 'LEFT' },
  { type: 'chooseCharacter', character: 'Cox' },
  { type: 'chooseCharacter', character: null },
  { type: 'ready', ready: true },
  { type: 'start' },
  { type: 'expectPlayers', count: 3 },
  { type: 'ladybugCount', count: 2 },
  { type: 'playSolo', settings: { litLamp: true, startLevel: 2 } },
  { type: 'createSession', expectedPlayers: 3, settings: { litLamp: false, startLevel: 1 } },
  { type: 'joinSession', code: 'K7F2' },
  { type: 'leave' },
  { type: 'settings', settings: { litLamp: true, startLevel: 5 } },
];

const here = { x: 1, y: 2 };

const frame: Frame = {
  type: 'frame',
  layoutVersion: 2,
  status: 'IN_GAME',
  numLevel: 1,
  score: 500,
  nbrPlayers: 2,
  ladybugs: [{
    name: 'Cox',
    color: 'RED',
    position: here,
    block: here,
    viewDirection: { x: 1, y: 0 },
    status: 'DEAD',
    leftLifes: 3,
    newLife: false,
    speedIndex: 1,
    eatenAMegaPoint: true,
    toBeTeleported: false,
    agonyDuration: 120,
    protectedFromGhosts: false,
    countsLives: true,
  }],
  team: [{ name: 'Cox', color: 'RED', status: 'DEAD', leftLifes: 3, newLife: false, countsLives: true }],
  ghostLives: [{ name: 'Krok', color: 'CYAN', leftLifes: 3 }],
  ghosts: [
    {
      name: 'Krok',
      color: 'CYAN',
      position: here,
      block: here,
      direction: { x: 0, y: 1 },
      status: 'DYING',
      computed: true,
      leftLifes: 1,
      countsLives: false,
      camouflage: false,
      dying: false,
      toBeTeleported: false,
      speedIndex: 2,
      moveStyle: 'MOVE_TO',
      maximumAttackDist: 5,
      target: null,
    },
  ],
  litLampMode: false,
  lamps: [here],
  contents: [{ coordinate: here, point: true, megaPoint: false, idRefFruit: 0 }],
  doors: [{ cell: here, openness: 0.5, approached: true }],
  revealedCells: [
    {
      coordinate: here,
      borderLeft: true,
      borderUp: false,
      borderRight: false,
      borderDown: true,
      notAccessible: false,
      point: true,
      megaPoint: false,
      ghostReviver: false,
      teleportation: false,
      idRefFruit: 0,
    },
  ],
  revealedWalls: [
    { coordinate: here, borderLeft: false, borderUp: true, borderRight: false, borderDown: true, notAccessible: true },
  ],
  scoreMessages: [{ position: here, value: '200', messageType: 'POINT', progress: 0.25 }],
  sounds: ['GHOST_EATEN'],
  opening: 'NONE',
};

const server: ServerMessage[] = [
  { type: 'welcome', protocolVersion: PROTOCOL_VERSION, playerName: 'Alex' },
  { type: 'sessionCreated', code: 'K7F2' },
  { type: 'notice', code: 'GHOST_TAKEN_OVER' },
  { type: 'rejected', reason: 'OUTDATED_PAGE' },
  {
    type: 'lobby',
    players: [
      { name: 'Alex', character: 'Cox', ready: true, organizer: true },
      { name: 'Sam', character: null, ready: false, organizer: false },
    ],
    characters: ['Cox', 'Krok'],
    canStart: true,
    expectedPlayers: 3,
    maxPlayers: 4,
    countdown: 2,
    ladybugs: [
      { name: 'Ladybug', color: 'RED' },
      { name: 'Paprika', color: 'BLUE' },
    ],
  },
  {
    type: 'layout',
    layoutVersion: 2,
    nbrBlocksByLine: 1,
    nbrLines: 1,
    levelRendering: 'LINES_RENDERING',
    debugHiddenCells: [{ x: 0, y: 0 }],
    cells: [
      {
        borderLeft: true,
        borderUp: false,
        borderRight: true,
        borderDown: false,
        notAccessible: false,
        ghostReviver: true,
        teleportation: false,
      },
    ],
  },
  frame,
  // la même image, avec un fantôme qui vise une case
  { ...frame, ghosts: frame.ghosts.map((ghost) => ({ ...ghost, target: { x: 3, y: 4 } })) },
  // l'image en différence, ici avec tous ses champs
  { ...frame, type: 'frameDelta' },
];

describe('contrat du protocole', () => {
  it('envoie les messages que le serveur attend', () => {
    expect(client).toStrictEqual(contract.client);
  });

  it('lit les messages que le serveur envoie', () => {
    expect(server).toStrictEqual(contract.server);
  });

  it('connaît les mêmes valeurs que les énumérations Java', () => {
    expect(contract.enums).toStrictEqual({
      MoveDirection: [...MOVE_DIRECTIONS],
      NoticeCode: [...NOTICE_CODES],
      GameStatus: [...GAME_STATUSES],
      LadybugStatus: [...LADYBUG_STATUSES],
      GhostStatus: [...GHOST_STATUSES],
      GhostColor: [...GHOST_COLORS],
      LadybugColor: [...LADYBUG_COLORS],
      MoveStyle: [...MOVE_STYLES],
      LevelRendering: [...LEVEL_RENDERINGS],
      MessageType: [...MESSAGE_TYPES],
      Sounds: [...SOUNDS],
      OpeningStep: [...OPENING_STEPS],
    });
  });
});
