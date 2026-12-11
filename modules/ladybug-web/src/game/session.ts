/** Ce que la page sait de la partie, mis à jour à chaque message du serveur. */
import type { GameStatus, LobbyState, ServerMessage } from '../protocol/messages';

export interface Session {
  connected: boolean;
  playerName: string | null;
  status: GameStatus | null;
  numLevel: number;
  score: number;
  lifes: number;
  /** La salle d'attente. */
  lobby: LobbyState | null;
  /** Le dernier refus du serveur, ou la perte de la liaison. */
  notice: string;
}

export const NEW_SESSION: Session = {
  connected: false,
  playerName: null,
  status: null,
  numLevel: 0,
  score: 0,
  lifes: 0,
  lobby: null,
  notice: '',
};

export function receive(session: Session, message: ServerMessage): Session {
  switch (message.type) {
    case 'welcome':
      return { ...session, connected: true, playerName: message.playerName };
    case 'rejected':
      return { ...session, notice: message.reason };
    case 'lobby':
      return { ...session, lobby: message, notice: '' };
    case 'frame':
      return {
        ...session,
        status: message.status,
        numLevel: message.numLevel,
        score: message.score,
        lifes: message.ladybug.leftLifes,
      };
    default:
      return session;
  }
}

export function disconnected(session: Session): Session {
  return { ...session, connected: false, notice: 'Connexion perdue : recharge la page.' };
}

/** La salle d'attente s'affiche sur l'écran de présentation du jeu. */
export function isWaiting(session: Session): boolean {
  return session.connected && session.status === 'PROGRAM_PRESENTATION';
}

export function isPlaying(session: Session): boolean {
  return session.connected && session.status === 'IN_GAME';
}

/** Ce navigateur est le premier arrivé : il règle la salle. */
export function isOrganizer(session: Session): boolean {
  return session.lobby?.players.some((player) => player.organizer && player.name === session.playerName) ?? false;
}

/** Le personnage de ce navigateur ; vide s'il regarde. */
export function myCharacter(session: Session): string {
  return session.lobby?.players.find((player) => player.name === session.playerName)?.character ?? '';
}

/** Une ligne par personne présente. */
export function describePlayers(session: Session): string {
  return (session.lobby?.players ?? [])
    .map((player) => {
      const you = player.name === session.playerName ? ' (toi)' : '';
      return `${player.name}${you} : ${player.character ?? 'regarde'}`;
    })
    .join('\n');
}

function describeWaiting(session: Session): string {
  const lobby = session.lobby;
  if (lobby === null) {
    return 'Entrée dans la salle…';
  }
  if (lobby.countdown > 0) {
    return `Départ dans ${lobby.countdown}…`;
  }
  if (lobby.expectedPlayers === 0) {
    return isOrganizer(session)
      ? 'Choisis le nombre de joueurs.'
      : 'L’organisateur choisit le nombre de joueurs.';
  }
  const seated = lobby.players.filter((player) => player.character !== null).length;
  if (seated >= lobby.expectedPlayers) {
    if (!lobby.canStart) {
      return 'Personne ne joue Ladybug.';
    }
    return 'Tout le monde est là : l’organisateur peut lancer.';
  }
  return `En attente : ${seated} / ${lobby.expectedPlayers} joueurs`;
}

export function describeSession(session: Session): string {
  if (session.playerName === null) {
    return 'Connexion au serveur…';
  }
  if (isWaiting(session)) {
    return describeWaiting(session);
  }
  if (isPlaying(session)) {
    return `Niveau ${session.numLevel}, score ${session.score}, vies ${session.lifes}`;
  }
  return session.status ?? '';
}
