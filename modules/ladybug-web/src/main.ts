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
    character: element<HTMLSelectElement>('#character'),
    start: element<HTMLButtonElement>('#start'),
    newOption: (name) => new Option(name),
    debug: element<HTMLElement>('#debug'),
  },
  new WebSocket(gameUrl(location)),
  window,
  screen,
);
