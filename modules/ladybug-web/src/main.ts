/**
  Copyright (C) 2026  Frédéric Lanic frederic.lanic@outlook.fr

  This program is free software: you can redistribute it and/or modify
  it under the terms of the GNU General Public License as published by
  the Free Software Foundation, either version 3 of the License, or
  any later version.

  This program is distributed in the hope that it will be useful,
  but WITHOUT ANY WARRANTY; without even the implied warranty of
  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  GNU General Public License for more details.

  You should have received a copy of the GNU General Public License
  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
/** Point d'entrée : retrouve les éléments de la page et ouvre la liaison avec le serveur. */
import { createSoundPlayer } from './audio/sounds';
import { currentLanguage, onLanguageChange, startLanguage, translatePage } from './i18n/language';
import { listenGamepad, type PadPlug } from './input/gamepad';
import { playIntro, rememberIntro, revealPage, shouldPlayIntro } from './intro/intro';
import { createScene } from './intro/scene';
import { gameUrl } from './net/connection';
import { pacerWithClock } from './net/playout';
import { IMAGES, type ImageName } from './render/images';
import { createStage } from './render/stage';
import { startChase } from './ui/chase';
import { copyText } from './ui/copy';
import { startMute } from './ui/mute';
import { type PageElements, startPage } from './ui/page';
import { reachableControls } from './ui/pad-navigation';

/** Remplacé à la construction par la version du pom.xml (voir vite.config.ts). */
declare const __VERSION__: string;

function element<T extends Element>(selector: string): T {
  const found = document.querySelector<T>(selector);
  if (!found) {
    throw new Error(`Élément absent de la page : ${selector}`);
  }
  return found;
}

const notice = element<HTMLElement>('#notice');
// la langue d'abord : tout ce qui suit s'écrit avec elle
onLanguageChange(() => {
  document.documentElement.lang = currentLanguage();
  translatePage(document);
});
startLanguage(element<HTMLSelectElement>('#language'), () => localStorage, navigator.language);
const screen = createStage(element<HTMLElement>('#game'), (reason) => {
  notice.textContent = reason;
});

/** Répète l'appel ; le résultat l'arrête. */
function every(callback: () => void, milliseconds: number): () => void {
  const timer = setInterval(callback, milliseconds);
  return () => clearInterval(timer);
}

const sounds = createSoundPlayer(
  () => new AudioContext(),
  async (url) => (await fetch(url)).arrayBuffer(),
);
// le navigateur n'autorise le son qu'après un geste du joueur
window.addEventListener('click', () => sounds.unlock());
window.addEventListener('keydown', () => sounds.unlock());
startMute(element<HTMLButtonElement>('#mute'), () => localStorage, (muted) => sounds.setMuted(muted));

const plugPad: PadPlug = (listener) =>
  listenGamepad(
    window,
    {
      // absent d'une page sans https, hors de ce poste : le jeu marche alors sans manette
      pads: () => navigator.getGamepads?.() ?? [],
      hasFocus: () => document.hasFocus(),
      now: () => performance.now(),
      every,
    },
    {
      ...listener,
      pressed: (button) => {
        // selon le navigateur, un bouton de manette vaut ou non un geste du joueur
        sounds.unlock();
        listener.pressed(button);
      },
    },
  );

element<HTMLElement>('#version').textContent = `Version ${__VERSION__}`;
startChase(element<HTMLElement>('#run-go'));
startChase(element<HTMLElement>('#run-back'));
const pageElements: PageElements = {
  info: element<HTMLElement>('#info'),
  notice,
  menu: {
    solo: element<HTMLButtonElement>('#menu-solo'),
    multiplayer: element<HTMLButtonElement>('#menu-multiplayer'),
    settings: element<HTMLButtonElement>('#menu-settings'),
    credits: element<HTMLButtonElement>('#menu-credits'),
    quit: element<HTMLButtonElement>('#menu-quit'),
    settingsView: element<HTMLElement>('#settings'),
    creditsView: element<HTMLElement>('#credits'),
    litLamp: element<HTMLInputElement>('#lit-lamp'),
    startLevel: element<HTMLSelectElement>('#start-level'),
    newOption: (value, label) => new Option(label, value),
  },
  room: element<HTMLElement>('#room'),
  lobbyForm: element<HTMLElement>('#lobby-form'),
  newSize: element<HTMLSelectElement>('#new-size'),
  create: element<HTMLButtonElement>('#create'),
  joinForm: element<HTMLFormElement>('#join-form'),
  code: element<HTMLInputElement>('#code'),
  join: element<HTMLButtonElement>('#join'),
  invite: element<HTMLElement>('#invite'),
  sessionCode: element<HTMLElement>('#session-code'),
  link: element<HTMLElement>('#link'),
  copyCode: element<HTMLButtonElement>('#copy-code'),
  copyLink: element<HTMLButtonElement>('#copy-link'),
  copy: (text) => copyText(text, navigator.clipboard, document),
  players: element<HTMLElement>('#players'),
  me: element<HTMLElement>('#me'),
  chosen: element<HTMLElement>('#chosen'),
  confirmed: element<HTMLElement>('#confirmed'),
  change: element<HTMLButtonElement>('#change'),
  countdown: element<HTMLElement>('#countdown'),
  announcement: element<HTMLElement>('#announcement'),
  board: element<HTMLElement>('#board'),
  confirm: element<HTMLElement>('#confirm'),
  confirmYes: element<HTMLButtonElement>('#confirm-yes'),
  confirmNo: element<HTMLButtonElement>('#confirm-no'),
  hud: element<HTMLElement>('#hud'),
  hudLevel: element<HTMLElement>('#hud-level'),
  hudScore: element<HTMLElement>('#hud-score'),
  livesCount: element<HTMLElement>('#lives-count'),
  lives: element<HTMLElement>('#lives'),
  newLife: () => {
    const life = document.createElement('span');
    life.className = 'life';
    return life;
  },
  lost: element<HTMLElement>('#lost'),
  sizeField: element<HTMLElement>('#size-field'),
  size: element<HTMLSelectElement>('#size'),
  ladybugField: element<HTMLElement>('#ladybug-field'),
  ladybugCount: element<HTMLSelectElement>('#ladybug-count'),
  character: element<HTMLSelectElement>('#character'),
  ready: element<HTMLButtonElement>('#ready'),
  start: element<HTMLButtonElement>('#start'),
  reachable: () => reachableControls(document),
  padHelp: element<HTMLElement>('#pad-help'),
  mute: element<HTMLButtonElement>('#mute'),
  newOption: (value, label) => new Option(label, value),
  portrait: element<HTMLElement>('#portrait'),
  newPortrait: (layers) => {
    const portrait = document.createElement('span');
    portrait.className = 'portrait';
    portrait.append(
      ...layers.map((layer) => {
        const image = loadImage(layer);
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
};

/** Le menu ne démarre qu'une fois visible : avant, ni le clavier ni la manette ne l'atteignent. */
function openMenu(): void {
  startPage(
    pageElements,
    // avec le menu, et pas avant : personne n'écouterait les premiers messages du serveur
    new WebSocket(gameUrl(location)),
    window,
    screen,
    location,
    sounds,
    pacerWithClock(() => performance.now(), every),
    plugPad,
  );
}

function loadImage(name: ImageName): HTMLImageElement {
  const image = new Image();
  image.src = IMAGES[name];
  return image;
}

const cover = element<HTMLCanvasElement>('#intro');
const content = element<HTMLElement>('main');
const pen = shouldPlayIntro({
  search: location.search,
  storage: () => sessionStorage,
  prefersReducedMotion: () => matchMedia('(prefers-reduced-motion: reduce)').matches,
})
  ? cover.getContext('2d')
  : null;
if (pen === null) {
  revealPage(cover, content);
  openMenu();
} else {
  rememberIntro(() => sessionStorage);
  playIntro(
    { cover, content, keys: window, nextFrame: (callback) => requestAnimationFrame(callback) },
    createScene(cover, pen, () => devicePixelRatio, loadImage),
    openMenu,
  );
}
