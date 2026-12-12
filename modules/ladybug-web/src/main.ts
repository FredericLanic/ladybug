/** Point d'entrée : retrouve les éléments de la page et ouvre la liaison avec le serveur. */
import { gameUrl } from './net/connection';
import { createStage } from './render/stage';
import { startPage } from './ui/page';

function element<T extends Element>(selector: string): T {
  const found = document.querySelector<T>(selector);
  if (!found) {
    throw new Error(`Élément absent de la page : ${selector}`);
  }
  return found;
}

const notice = element<HTMLElement>('#notice');
const screen = createStage(element<HTMLElement>('#game'), (reason) => {
  notice.textContent = reason;
});

startPage(
  {
    info: element<HTMLElement>('#info'),
    notice,
    room: element<HTMLElement>('#room'),
    players: element<HTMLElement>('#players'),
    sizeField: element<HTMLElement>('#size-field'),
    size: element<HTMLSelectElement>('#size'),
    character: element<HTMLSelectElement>('#character'),
    ready: element<HTMLButtonElement>('#ready'),
    start: element<HTMLButtonElement>('#start'),
    newOption: (value, label) => new Option(label, value),
    debug: element<HTMLElement>('#debug'),
  },
  new WebSocket(gameUrl(location)),
  window,
  screen,
);
