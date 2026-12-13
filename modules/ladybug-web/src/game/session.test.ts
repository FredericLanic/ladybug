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
import { describe, expect, it } from 'vitest';

import type { LobbyState, Player } from '../protocol/messages';
import { sampleFrame } from '../testing/sample-frame';
import { sampleLobby } from '../testing/sample-lobby';
import {
  describeSession,
  disconnected,
  isOrganizer,
  isOver,
  isPlaying,
  isWaiting,
  listOthers,
  myCharacter,
  NEW_SESSION,
  receive,
  request,
} from './session';

const welcome = { type: 'welcome', protocolVersion: 3, playerName: 'joueur-1' } as const;
const welcomed = receive(NEW_SESSION, welcome);
const inSession = receive(request(welcomed, 'session'), welcome);
const waiting = receive(inSession, sampleFrame('PROGRAM_PRESENTATION'));
const inRoom = (changes: Partial<LobbyState> = {}) => receive(waiting, sampleLobby(changes));
const guest: Player = { name: 'joueur-2', character: null, ready: false, organizer: false };

describe('état de la partie', () => {
  it('attend d’abord le serveur', () => {
    expect(describeSession(NEW_SESSION)).toBe('Connexion au serveur…');
    expect(isWaiting(NEW_SESSION)).toBe(false);
    expect(describeSession(welcomed)).toBe('');
    expect(describeSession(receive(welcomed, sampleFrame('PROGRAM_PRESENTATION')))).toBe('');
    expect(describeSession(waiting)).toBe('Entrée dans la salle…');
    expect(isOrganizer(waiting)).toBe(false);
    expect(myCharacter(waiting)).toBe('');
    expect(listOthers(waiting)).toStrictEqual([]);
  });

  it('dit qui d’autre est là et avec quel personnage', () => {
    const session = inRoom({ players: [...sampleLobby().players, guest] });

    expect(isOrganizer(session)).toBe(true);
    expect(myCharacter(session)).toBe('Ladybug');
    expect(listOthers(session)).toStrictEqual([{ character: null, text: 'Spectateur' }]);
  });

  it('dit qui est prêt', () => {
    const playing = { ...guest, character: 'Blinky' };

    expect(listOthers(inRoom({ players: [{ ...playing, ready: true }] }))).toStrictEqual([
      { character: 'Blinky', text: 'Blinky ✅ prêt' },
    ]);
    expect(listOthers(inRoom({ players: [playing] }))).toStrictEqual([
      { character: 'Blinky', text: 'Blinky ⏳ pas prêt' },
    ]);
  });

  it('n’écrit que ce que les boutons ne disent pas', () => {
    expect(describeSession(inRoom())).toBe('');
    expect(describeSession(inRoom({ players: [guest] }))).toBe('L’organisateur choisit le nombre de joueurs.');
    expect(describeSession(inRoom({ expectedPlayers: 1 }))).toBe('');
    expect(describeSession(inRoom({ expectedPlayers: 1, players: [guest] }))).toBe('Personne ne joue Ladybug.');
  });

  it('affiche le niveau, le score et les vies pendant la partie', () => {
    const playing = receive(welcomed, sampleFrame('IN_GAME'));

    expect(isPlaying(playing)).toBe(true);
    expect(isWaiting(playing)).toBe(false);
    expect(describeSession(playing)).toBe('Niveau 1, score 500, vies 3');
    expect(describeSession(receive(welcomed, sampleFrame('LEVEL_END')))).toBe('LEVEL_END');
  });

  it('retient un refus, que la salle efface, et la perte de la liaison', () => {
    const refused = receive(welcomed, { type: 'rejected', reason: 'Personnage indisponible' });
    expect(refused.notice).toBe('Personnage indisponible');
    expect(receive(refused, sampleLobby()).notice).toBe('');

    const lost = disconnected(receive(welcomed, sampleFrame('IN_GAME')));

    expect(isPlaying(lost)).toBe(false);
    expect(lost.notice).toContain('Connexion perdue');
  });

  it('entre en solo à l’accueil qui suit la demande, sans rien garder de l’autre salle', () => {
    const solo = receive(request(inRoom(), 'solo'), welcome);

    expect(solo.place).toBe('solo');
    expect(solo.lobby).toBeNull();
    expect(solo.status).toBeNull();
    expect(solo.requested).toBeNull();
    expect(solo.ghostColors).toStrictEqual(waiting.ghostColors);
    expect(receive(request(solo, 'shared'), welcome).place).toBe('shared');
    expect(receive(request(solo, 'solo'), { type: 'rejected', reason: 'non' }).requested).toBeNull();
  });

  it('dit quand la partie solo est finie', () => {
    const solo = receive(request(welcomed, 'solo'), welcome);
    const started = receive(receive(solo, sampleLobby()), sampleFrame('IN_GAME'));

    expect(isOver(receive(solo, sampleFrame('PROGRAM_PRESENTATION')))).toBe(false);
    expect(isOver(started)).toBe(false);
    expect(isOver(receive(started, sampleFrame('PROGRAM_PRESENTATION')))).toBe(true);
    expect(describeSession(receive(solo, sampleFrame('PROGRAM_PRESENTATION')))).toBe('');
  });

  it('retient le code de la session, créée ou rejointe', () => {
    const joined = receive(request(welcomed, 'session', 'K7PM'), welcome);

    expect(joined.place).toBe('session');
    expect(joined.code).toBe('K7PM');
    expect(receive(inSession, { type: 'sessionCreated', code: 'AB23' }).code).toBe('AB23');
    expect(receive(request(joined, 'shared'), welcome).code).toBe('');
  });

  it('ignore le labyrinthe, qui ne la concerne pas', () => {
    expect(receive(welcomed, { type: 'layout' } as never)).toBe(welcomed);
  });
});
