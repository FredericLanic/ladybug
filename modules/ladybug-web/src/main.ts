/** Point d'entrée : retrouve les éléments de la page et ouvre la liaison avec le serveur. */
import { gameUrl } from './net/connection';
import { startPage } from './ui/page';

function element<T extends Element>(selector: string): T {
  const found = document.querySelector<T>(selector);
  if (!found) {
    throw new Error(`Élément absent de la page : ${selector}`);
  }
  return found;
}

startPage(
  {
    info: element<HTMLElement>('#info'),
    notice: element<HTMLElement>('#notice'),
    character: element<HTMLSelectElement>('#character'),
    start: element<HTMLButtonElement>('#start'),
    newOption: (name) => new Option(name),
  },
  new WebSocket(gameUrl(location)),
  window,
);
