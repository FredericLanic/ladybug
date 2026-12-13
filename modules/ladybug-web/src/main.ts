/** Point d'entrée : retrouve les éléments de la page et ouvre la liaison avec le serveur. */
import { gameUrl } from './net/connection';
import { IMAGES } from './render/images';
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
    panel: element<HTMLElement>('#panel'),
    room: element<HTMLElement>('#room'),
    players: element<HTMLElement>('#players'),
    me: element<HTMLElement>('#me'),
    chosen: element<HTMLElement>('#chosen'),
    confirmed: element<HTMLElement>('#confirmed'),
    change: element<HTMLButtonElement>('#change'),
    countdown: element<HTMLElement>('#countdown'),
    sizeField: element<HTMLElement>('#size-field'),
    size: element<HTMLSelectElement>('#size'),
    character: element<HTMLSelectElement>('#character'),
    ready: element<HTMLButtonElement>('#ready'),
    start: element<HTMLButtonElement>('#start'),
    newOption: (value, label) => new Option(label, value),
    portrait: element<HTMLElement>('#portrait'),
    newPortrait: (layers) => {
      const portrait = document.createElement('span');
      portrait.className = 'portrait';
      portrait.append(
        ...layers.map((layer) => {
          const image = new Image();
          image.src = IMAGES[layer];
          image.alt = '';
          return image;
        }),
      );
      return portrait;
    },
    newLine: (...parts) => {
      const line = document.createElement('div');
      line.append(...parts);
      return line;
    },
    debug: element<HTMLElement>('#debug'),
  },
  new WebSocket(gameUrl(location)),
  window,
  screen,
);
