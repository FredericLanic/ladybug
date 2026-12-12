import { describe, expect, it } from 'vitest';

import type { LobbyState, Player } from '../protocol/messages';
import { sampleFrame } from '../testing/sample-frame';
import { sampleLobby } from '../testing/sample-lobby';
import {
  describePlayers,
  describeSession,
  disconnected,
  isOrganizer,
  isPlaying,
  isWaiting,
  myCharacter,
  NEW_SESSION,
  receive,
} from './session';

const welcomed = receive(NEW_SESSION, { type: 'welcome', protocolVersion: 1, playerName: 'joueur-1' });
const waiting = receive(welcomed, sampleFrame('PROGRAM_PRESENTATION'));
const inRoom = (changes: Partial<LobbyState> = {}) => receive(waiting, sampleLobby(changes));
const guest: Player = { name: 'joueur-2', character: null, ready: false, organizer: false };

describe('état de la partie', () => {
  it('attend d’abord le serveur', () => {
    expect(describeSession(NEW_SESSION)).toBe('Connexion au serveur…');
    expect(isWaiting(NEW_SESSION)).toBe(false);
    expect(describeSession(welcomed)).toBe('');
    expect(describeSession(waiting)).toBe('Entrée dans la salle…');
    expect(isOrganizer(waiting)).toBe(false);
    expect(myCharacter(waiting)).toBe('');
    expect(describePlayers(waiting)).toBe('');
  });

  it('dit qui est là et avec quel personnage', () => {
    const session = inRoom({ players: [...sampleLobby().players, guest] });

    expect(isOrganizer(session)).toBe(true);
    expect(myCharacter(session)).toBe('Ladybug');
    expect(describePlayers(session)).toBe('joueur-1 (toi) : Ladybug\njoueur-2 : regarde');
  });

  it('dit qui est prêt', () => {
    const session = inRoom({ players: [{ ...guest, character: 'Blinky', ready: true }] });

    expect(describePlayers(session)).toBe('joueur-2 : Blinky, prêt');
  });

  it('suit la salle jusqu’au départ', () => {
    expect(describeSession(inRoom({ canStart: false }))).toBe('Choisis le nombre de joueurs.');
    expect(describeSession(inRoom({ players: [guest], canStart: false }))).toBe('L’organisateur choisit le nombre de joueurs.');
    expect(describeSession(inRoom({ expectedPlayers: 2, canStart: false }))).toBe('En attente : 1 / 2 joueurs');
    expect(describeSession(inRoom({ expectedPlayers: 1 }))).toBe('Tout le monde est prêt : l’organisateur peut lancer.');
    expect(describeSession(inRoom({ expectedPlayers: 1, countdown: 3 }))).toBe('Départ dans 3…');
    expect(describeSession(inRoom({ expectedPlayers: 1, canStart: false }))).toBe('En attente : 0 / 1 joueurs prêts');
    const blinky = { name: 'joueur-1', character: 'Blinky', ready: true, organizer: true };
    expect(describeSession(inRoom({ expectedPlayers: 1, canStart: false, players: [blinky] }))).toBe(
      'Personne ne joue Ladybug.',
    );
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

  it('ignore le labyrinthe, qui ne la concerne pas', () => {
    expect(receive(welcomed, { type: 'layout' } as never)).toBe(welcomed);
  });
});
