/** La page : relie le serveur, le clavier et les éléments affichés. */
import { canStart, describeSession, disconnected, isPlaying, NEW_SESSION, receive, type Session } from '../game/session';
import { listenKeyboard, type KeyTarget } from '../input/keyboard';
import { connect, type SocketLike } from '../net/connection';
import type { Screen } from '../render/stage';
import { describeDebug } from './debug-panel';

export interface PageElements {
  info: Pick<HTMLElement, 'textContent'>;
  notice: Pick<HTMLElement, 'textContent'>;
  character: Pick<HTMLSelectElement, 'value' | 'disabled' | 'replaceChildren'>;
  start: Pick<HTMLButtonElement, 'disabled' | 'addEventListener'>;
  debug: Pick<HTMLElement, 'textContent' | 'hidden'>;
  newOption(name: string): HTMLOptionElement;
}

export function startPage(elements: PageElements, socket: SocketLike, keys: KeyTarget, screen: Screen): void {
  let session = NEW_SESSION;
  let listed = '';
  // la partie est demandée : un second clic serait refusé par le serveur
  let asked = false;
  let debug = false;

  const show = (next: Session) => {
    session = next;
    asked = asked && canStart(session);
    elements.info.textContent = describeSession(session);
    elements.notice.textContent = session.notice;
    elements.start.disabled = asked || !canStart(session);
    elements.character.disabled = !canStart(session);
    // 25 images par seconde : la liste n'est refaite que si elle change, sinon le choix serait perdu
    if (session.characters.join() !== listed) {
      listed = session.characters.join();
      const chosen = elements.character.value;
      elements.character.replaceChildren(...session.characters.map((name) => elements.newOption(name)));
      elements.character.value = chosen === '' ? session.characters[0] : chosen;
    }
  };

  const send = connect(socket, {
    received: (message) => {
      // après un refus, on peut redemander
      asked = asked && message.type !== 'rejected';
      show(receive(session, message));
      if (message.type === 'layout' || message.type === 'frame') {
        screen.draw(message);
      }
      if (debug && message.type === 'frame') {
        elements.debug.textContent = describeDebug(message);
      }
    },
    closed: () => show(disconnected(session)),
  });

  elements.start.addEventListener('click', () => {
    send({ type: 'chooseCharacter', character: elements.character.value });
    send({ type: 'start' });
    asked = true;
    show({ ...session, notice: '' });
  });

  listenKeyboard(
    keys,
    () => isPlaying(session),
    (direction) => send({ type: 'move', direction }),
    () => {
      debug = !debug;
      elements.debug.hidden = !debug;
      screen.setDebug(debug);
    },
  );

  show(session);
}
