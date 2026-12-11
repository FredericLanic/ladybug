import type { LobbyState } from '../protocol/messages';

/** Pour les tests : une salle où « joueur-1 », organisateur, tient Ladybug. */
export function sampleLobby(changes: Partial<LobbyState> = {}): LobbyState {
  return {
    type: 'lobby',
    players: [{ name: 'joueur-1', character: 'Ladybug', ready: false, organizer: true }],
    characters: ['Ladybug', 'Blinky'],
    canStart: true,
    expectedPlayers: 0,
    maxPlayers: 4,
    countdown: 0,
    ...changes,
  };
}
