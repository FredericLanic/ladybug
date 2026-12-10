/** Les flèches du clavier, envoyées au serveur pendant la partie. */
import type { MoveDirection } from '../protocol/messages';

const DIRECTIONS: Record<string, MoveDirection> = {
  ArrowUp: 'UP',
  ArrowDown: 'DOWN',
  ArrowLeft: 'LEFT',
  ArrowRight: 'RIGHT',
};

export type KeyTarget = Pick<Window, 'addEventListener'>;

export function listenKeyboard(target: KeyTarget, isPlaying: () => boolean, move: (direction: MoveDirection) => void) {
  target.addEventListener('keydown', (event) => {
    const direction = DIRECTIONS[event.key];
    if (direction === undefined || !isPlaying()) {
      return;
    }
    // la flèche ne doit pas faire défiler la page
    event.preventDefault();
    // les répétitions d'une touche tenue sont envoyées aussi : le serveur oublie la direction
    // à chaque nouveau niveau
    move(direction);
  });
}
