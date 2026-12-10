/** Ce que la page sait de la partie, mis à jour à chaque message du serveur. */
import type { GameStatus, ServerMessage } from '../protocol/messages';

/** Le nom du personnage principal côté serveur (PlayerInputs.LADYBUG). */
export const LADYBUG = 'Ladybug';

export interface Session {
  connected: boolean;
  playerName: string | null;
  status: GameStatus | null;
  numLevel: number;
  score: number;
  lifes: number;
  /** Ladybug et les fantômes vus dans la partie (le vrai salon viendra en W6). */
  characters: string[];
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
  characters: [LADYBUG],
  notice: '',
};

export function receive(session: Session, message: ServerMessage): Session {
  switch (message.type) {
    case 'welcome':
      return { ...session, connected: true, playerName: message.playerName };
    case 'rejected':
      return { ...session, notice: message.reason };
    case 'frame': {
      // un fantôme caché n'est pas envoyé : on garde les noms déjà vus
      const names = new Set([...session.characters, ...message.ghosts.map((ghost) => ghost.name)]);
      return {
        ...session,
        status: message.status,
        numLevel: message.numLevel,
        score: message.score,
        lifes: message.ladybug.leftLifes,
        characters: [...names],
      };
    }
    default:
      return session;
  }
}

export function disconnected(session: Session): Session {
  return { ...session, connected: false, notice: 'Connexion perdue : recharge la page.' };
}

/** Le serveur n'accepte de lancer une partie que depuis la présentation. */
export function canStart(session: Session): boolean {
  return session.connected && session.status === 'PROGRAM_PRESENTATION';
}

export function isPlaying(session: Session): boolean {
  return session.connected && session.status === 'IN_GAME';
}

export function describeSession(session: Session): string {
  if (session.playerName === null) {
    return 'Connexion au serveur…';
  }
  if (canStart(session)) {
    return `${session.playerName}, choisis ton personnage.`;
  }
  if (isPlaying(session)) {
    return `Niveau ${session.numLevel}, score ${session.score}, vies ${session.lifes}`;
  }
  return session.status ?? '';
}
