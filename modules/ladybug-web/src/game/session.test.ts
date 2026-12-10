import { describe, expect, it } from 'vitest';

import { sampleFrame } from '../testing/sample-frame';
import { canStart, describeSession, disconnected, isPlaying, NEW_SESSION, receive } from './session';

const welcomed = receive(NEW_SESSION, { type: 'welcome', protocolVersion: 1, playerName: 'joueur-1' });

describe('état de la partie', () => {
  it('attend d’abord le serveur', () => {
    expect(describeSession(NEW_SESSION)).toBe('Connexion au serveur…');
    expect(canStart(NEW_SESSION)).toBe(false);
    expect(describeSession(welcomed)).toBe('');
  });

  it('propose de lancer la partie à la présentation, avec Ladybug et les fantômes vus', () => {
    const presentation = receive(welcomed, sampleFrame('PROGRAM_PRESENTATION'));

    expect(canStart(presentation)).toBe(true);
    expect(isPlaying(presentation)).toBe(false);
    expect(presentation.characters).toStrictEqual(['Ladybug', 'Blinky']);
    expect(describeSession(presentation)).toBe('joueur-1, choisis ton personnage.');
  });

  it('garde un fantôme qui n’est plus envoyé', () => {
    const seen = receive(welcomed, sampleFrame('IN_GAME'));

    const hidden = receive(seen, { ...sampleFrame('IN_GAME'), ghosts: [] });

    expect(hidden.characters).toStrictEqual(['Ladybug', 'Blinky']);
  });

  it('affiche le niveau, le score et les vies pendant la partie', () => {
    const playing = receive(welcomed, sampleFrame('IN_GAME'));

    expect(isPlaying(playing)).toBe(true);
    expect(describeSession(playing)).toBe('Niveau 1, score 500, vies 3');
    expect(describeSession(receive(welcomed, sampleFrame('LEVEL_END')))).toBe('LEVEL_END');
  });

  it('retient un refus et la perte de la liaison', () => {
    expect(receive(welcomed, { type: 'rejected', reason: 'Personnage indisponible' }).notice).toBe(
      'Personnage indisponible',
    );

    const lost = disconnected(receive(welcomed, sampleFrame('IN_GAME')));

    expect(isPlaying(lost)).toBe(false);
    expect(lost.notice).toContain('Connexion perdue');
  });

  it('ignore les messages qui ne la concernent pas encore', () => {
    expect(receive(welcomed, { type: 'lobby', players: [], characters: [], canStart: false })).toBe(welcomed);
  });
});
