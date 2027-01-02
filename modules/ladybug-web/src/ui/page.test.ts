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
import { setLanguage } from '../i18n/language';
import { describe, expect, it, onTestFinished, vi } from 'vitest';

import type { OpeningStep, ServerMessage } from '../protocol/messages';
import type { KeyTarget } from '../input/keyboard';
import type { SocketLike } from '../net/connection';
import { fakeMenu } from '../testing/fake-menu';
import { fakePad } from '../testing/fake-pad';
import { fakeTarget } from '../testing/fake-target';
import { sampleFrame } from '../testing/sample-frame';
import { sampleLobby } from '../testing/sample-lobby';
import { immediatePacer, type Paced, type PacerFactory, type Release } from '../net/playout';
import { startPage, type PageElements } from './page';

function setUp(search = '', pace: PacerFactory = immediatePacer) {
  const socket = { ...fakeTarget(), send: vi.fn() };
  const keys = fakeTarget();
  const reachable = vi.fn((): unknown[] => []);
  const padHelp = { hidden: true };
  const mute = { click: vi.fn() };
  const pad = fakePad();
  const info = { textContent: '' };
  const notice = { textContent: '' };
  const choice = () => ({ ...fakeTarget(), value: '', disabled: false, replaceChildren: vi.fn() });
  const room = { hidden: false };
  const lobbyForm = { hidden: false };
  const create = { ...fakeTarget(), disabled: false };
  const joinForm = fakeTarget();
  const code = { value: '' };
  const join = { disabled: false };
  const invite = { hidden: false };
  const sessionCode = { textContent: '' };
  const link = { textContent: '' };
  const copyButton = () => ({ ...fakeTarget(), classList: { add: vi.fn(), remove: vi.fn() } });
  const copyCode = copyButton();
  const copyLink = copyButton();
  const copy = vi.fn().mockResolvedValue(true);
  const menu = fakeMenu();
  const players = { replaceChildren: vi.fn() };
  const portrait = { replaceChildren: vi.fn() };
  const sizeField = { hidden: false };
  const size = choice();
  const ladybugField = { hidden: false };
  const ladybugCount = choice();
  const character = { ...choice(), hidden: false };
  const start = { ...fakeTarget(), disabled: false, hidden: false };
  const ready = { ...fakeTarget(), disabled: false, hidden: false };
  const me = { hidden: false };
  const chosen = { textContent: '', hidden: false };
  const confirmed = { hidden: false };
  const change = { ...fakeTarget(), hidden: false };
  const countdown = { textContent: '', hidden: false };
  const announcement = { textContent: '', hidden: false };
  const lost = { hidden: false };
  const board = { hidden: false };
  const confirm = { hidden: false };
  const confirmYes = { ...fakeTarget(), focus: vi.fn() };
  const confirmNo = fakeTarget();
  const hud = { hidden: false };
  const hudLevel = { textContent: '' };
  const hudScore = { textContent: '' };
  const livesCount = { textContent: '' };
  const lives = { replaceChildren: vi.fn(), ariaLabel: '' };
  const newLife = () => 'rond';
  const debug = { textContent: '', hidden: true };
  const newOption = (value: string, label: string) => `${value}:${label}`;
  const newPortrait = (layers: string[]) => `[${layers.join('+')}]`;
  const newLine = (...parts: string[]) => parts.join(' ');
  const form = { lobbyForm, create, joinForm, code, join, invite, sessionCode, link, copyCode, copyLink, copy, board, confirm, confirmYes, confirmNo, lost, hud, hudLevel, hudScore, livesCount, lives, newLife };
  const elements = { ...form, info, notice, menu, room, me, chosen, confirmed, change, countdown, announcement, players, sizeField, size, ladybugField, ladybugCount, character, ready, start, debug, newOption, portrait, newPortrait, newLine, reachable, padHelp, mute };
  const screen = { draw: vi.fn(), setDebug: vi.fn() };
  const speaker = { play: vi.fn(), stop: vi.fn() };
  const address = { origin: 'http://pc:8080', search };
  startPage(
    elements as unknown as PageElements,
    socket as unknown as SocketLike,
    keys as unknown as KeyTarget,
    screen,
    address,
    speaker,
    pace,
    pad.plug,
  );
  pad.connect();
  const receive = (message: ServerMessage) => socket.emit('message', { data: JSON.stringify(message) });
  const welcome = () => receive({ type: 'welcome', protocolVersion: 6, playerName: 'joueur-1' });
  const sent = () => socket.send.mock.calls.map(([text]) => JSON.parse(text));
  /** Arrive dans une session : la salle n'existe que là. */
  const enter = () => {
    welcome();
    create.emit('click');
    welcome();
    socket.send.mockClear();
  };
  return { ...form, enter, portrait, socket, keys, pad, reachable, padHelp, mute, info, notice, menu, room, me, chosen, confirmed, change, countdown, announcement, players, sizeField, size, ladybugField, ladybugCount, character, ready, start, debug, screen, speaker, receive, welcome, sent };
}

/** La liste déroulante des personnages, telle que la manette la parcourt. */
function asPadList(list: { emit(type: string): void }, values: string[]) {
  return Object.assign(list, {
    options: values.map((value) => ({ value })),
    classList: { add: vi.fn(), remove: vi.fn() },
    focus: vi.fn(),
    click: vi.fn(),
    dispatchEvent: (event: Event) => list.emit(event.type),
  });
}

setLanguage('fr');

describe('page', () => {
  it('quitte la session en ouvrant une autre rubrique', () => {
    const { menu, room, enter, receive, sent } = setUp();
    enter();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    expect(room.hidden).toBe(false);

    menu.credits.emit('click', {});

    expect(room.hidden).toBe(true);
    expect(menu.creditsView.hidden).toBe(false);
    expect(sent()).toStrictEqual([{ type: 'leave' }]);
  });

  it('ne montre le labyrinthe qu’à partir de la partie', () => {
    const { board, enter, receive } = setUp();
    expect(board.hidden).toBe(true);
    enter();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    expect(board.hidden).toBe(true);

    // lancement : la salle l'annonce avant la première image de la partie
    receive(sampleLobby({ countdown: 5 }));
    expect(board.hidden).toBe(true);

    receive(sampleFrame('IN_GAME'));
    expect(board.hidden).toBe(false);
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    expect(board.hidden).toBe(true);
  });

  it('demande confirmation avec Échap avant de quitter la partie', () => {
    const { confirm, confirmYes, confirmNo, keys, enter, receive, sent } = setUp();
    const escape = () => keys.emit('keydown', { key: 'Escape' });
    enter();
    receive(sampleFrame('IN_GAME'));
    expect(confirm.hidden).toBe(true);

    escape();
    expect(confirm.hidden).toBe(false);
    expect(confirmYes.focus).toHaveBeenCalled();
    escape();
    expect(confirm.hidden).toBe(true);
    escape();
    confirmNo.emit('click');
    expect(confirm.hidden).toBe(true);
    expect(sent()).toStrictEqual([]);

    escape();
    confirmYes.emit('click');
    expect(confirm.hidden).toBe(true);
    expect(sent()).toStrictEqual([{ type: 'leave' }]);
  });

  it('referme avec Échap la rubrique ouverte hors partie', () => {
    const { menu, lobbyForm, keys, welcome, receive, sent } = setUp();
    welcome();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    menu.multiplayer.emit('click', {});
    expect(lobbyForm.hidden).toBe(false);

    keys.emit('keydown', { key: 'Escape' });

    expect(lobbyForm.hidden).toBe(true);
    expect(sent()).toStrictEqual([]);
  });

  it('dirige avec le stick pendant la partie seulement', () => {
    const { pad, enter, receive, sent } = setUp();
    enter();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    pad.hold({ axes: [1, 0, 0, 0] });
    receive(sampleFrame('LEVEL_STARTING'));
    pad.hold({ axes: [0, 1, 0, 0] });
    expect(sent()).toStrictEqual([]);

    receive(sampleFrame('IN_GAME'));
    pad.hold({ axes: [-1, 0, 0, 0] });
    expect(sent()).toStrictEqual([{ type: 'move', direction: 'LEFT' }]);
  });

  it('quitte la partie à la manette : ⧉ pose la question, B dit non, A dit oui', () => {
    const { confirm, pad, enter, receive, sent } = setUp();
    enter();
    receive(sampleFrame('IN_GAME'));
    pad.press('A');
    expect(confirm.hidden).toBe(true);

    pad.press('VIEW');
    expect(confirm.hidden).toBe(false);
    // la question ouverte, ⧉ et le stick ne font plus rien
    pad.press('VIEW');
    pad.hold({ axes: [1, 0, 0, 0] });
    expect(confirm.hidden).toBe(false);
    pad.press('B');
    expect(confirm.hidden).toBe(true);
    expect(sent()).toStrictEqual([]);

    pad.press('VIEW');
    pad.press('A');
    expect(confirm.hidden).toBe(true);
    expect(sent()).toStrictEqual([{ type: 'leave' }]);
  });

  it('choisit dans la salle avec la croix ou le stick, sans les personnages pris', () => {
    const { pad, reachable, character, enter, receive, sent } = setUp();
    enter();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    receive(
      sampleLobby({
        players: [
          { name: 'joueur-1', character: 'Ladybug', ready: false, organizer: true },
          { name: 'joueur-2', character: 'Krok', ready: false, organizer: false },
        ],
      }),
    );
    reachable.mockReturnValue([asPadList(character, ['Ladybug', 'Krok', ''])]);

    pad.press('RIGHT');
    expect(sent()).toStrictEqual([]);
    pad.hold({ axes: [1, 0, 0, 0] });
    expect(sent()).toStrictEqual([{ type: 'chooseCharacter', character: null }]);
    pad.press('A');
    expect(sent().at(-1)).toStrictEqual({ type: 'chooseCharacter', character: 'Ladybug' });
  });

  it('lance la partie avec ≡ seulement quand « Lancer » est possible', () => {
    const { pad, enter, receive, sent } = setUp();
    enter();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    receive(sampleLobby({ canStart: false }));
    pad.press('MENU');
    expect(sent()).toStrictEqual([]);

    receive(sampleLobby());
    pad.press('MENU');
    // la demande est partie : un second appui ne la répète pas
    pad.press('MENU');
    expect(sent()).toStrictEqual([{ type: 'start' }]);
  });

  it('revient avec B : ferme la rubrique, ou quitte la salle une seule fois', () => {
    const { pad, menu, welcome, enter, receive, sent } = setUp();
    welcome();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    menu.credits.emit('click');
    pad.press('B');
    expect(menu.creditsView.hidden).toBe(true);
    expect(sent()).toStrictEqual([]);

    enter();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    pad.press('B');
    // le serveur n'a pas encore répondu : un second départ serait de trop
    pad.press('B');
    expect(sent()).toStrictEqual([{ type: 'leave' }]);
    welcome();
    pad.press('B');
    expect(sent()).toHaveLength(1);
  });

  it('montre l’aide de la manette tant que ⧉ est tenu au menu', () => {
    const { pad, padHelp } = setUp();
    pad.hold({ buttons: ['VIEW'] });
    expect(padHelp.hidden).toBe(false);
    pad.hold({});
    expect(padHelp.hidden).toBe(true);
  });

  it('en partie, coupe le son avec la croix et vibre quand mon personnage se téléporte', () => {
    const { pad, mute, enter, receive } = setUp();
    enter();
    receive(sampleLobby());
    const frame = sampleFrame('IN_GAME');
    const [ladybug] = frame.ladybugs;
    receive({ ...frame, ladybugs: [{ ...ladybug, name: 'Ladybug', eatenAMegaPoint: false, toBeTeleported: false }] });
    expect(pad.playEffect).not.toHaveBeenCalled();

    receive({ ...frame, ladybugs: [{ ...ladybug, name: 'Ladybug', eatenAMegaPoint: false, toBeTeleported: true }] });
    expect(pad.playEffect).toHaveBeenCalledWith('dual-rumble', expect.objectContaining({ duration: 50 }));
    pad.press('UP');
    expect(mute.click).toHaveBeenCalledOnce();
  });

  it('ne propose pas de quitter hors partie, et retire la question à la fin', () => {
    const { confirm, keys, enter, receive } = setUp();
    enter();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    keys.emit('keydown', { key: 'Escape' });
    expect(confirm.hidden).toBe(true);

    receive(sampleFrame('IN_GAME'));
    keys.emit('keydown', { key: 'Escape' });
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    expect(confirm.hidden).toBe(true);
  });

  it('commence en attente, sans pouvoir lancer de partie', () => {
    const { info, start, character, size, room } = setUp();

    expect(info.textContent).toBe('Connexion au serveur…');
    expect(room.hidden).toBe(true);
    expect(start.disabled).toBe(true);
    expect(size.disabled).toBe(true);
    expect(character.disabled).toBe(true);
  });

  it('montre la salle et ne refait les listes qu’avec elle', () => {
    const { room, players, sizeField, size, character, start, enter, receive } = setUp();

    enter();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    receive(sampleLobby({ expectedPlayers: 2 }));
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    expect(room.hidden).toBe(false);
    expect(players.replaceChildren).toHaveBeenLastCalledWith();
    expect(size.disabled).toBe(false);
    expect(size.value).toBe('2');
    expect(size.replaceChildren).toHaveBeenCalledExactlyOnceWith('0:Choisir…', '1:1', '2:2', '3:3', '4:4');
    expect(character.value).toBe('Ladybug');
    expect(character.replaceChildren).toHaveBeenCalledExactlyOnceWith('Ladybug:Ladybug', 'Krok:Krok', ':Regarder');
    expect(start.disabled).toBe(false);
    expect(sizeField.hidden).toBe(false);
    expect(start.hidden).toBe(false);
  });

  it('ne montre le réglage et le départ qu’à l’organisateur', () => {
    const { sizeField, size, start, character, enter, receive } = setUp();
    enter();
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    receive(sampleLobby({ players: [{ name: 'joueur-1', character: null, ready: false, organizer: false }] }));

    expect(sizeField.hidden).toBe(true);
    expect(start.hidden).toBe(true);
    expect(size.disabled).toBe(true);
    expect(start.disabled).toBe(true);
    expect(character.disabled).toBe(false);
    expect(character.value).toBe('');
  });

  it('règle le nombre de Ladybug, pour l’organisateur seulement', () => {
    const { ladybugField, ladybugCount, sent, enter, receive } = setUp();
    enter();
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    receive(sampleLobby());
    expect(ladybugField.hidden).toBe(false);
    expect(ladybugCount.disabled).toBe(false);
    expect(ladybugCount.replaceChildren).toHaveBeenLastCalledWith('1:1', '2:2', '3:3', '4:4');
    expect(ladybugCount.value).toBe('1');

    ladybugCount.value = '2';
    ladybugCount.emit('change');
    expect(sent()).toStrictEqual([{ type: 'ladybugCount', count: 2 }]);

    receive(
      sampleLobby({
        players: [{ name: 'joueur-1', character: null, ready: false, organizer: false }],
        ladybugs: [
          { name: 'Ladybug', color: 'BLUE' },
          { name: 'Paprika', color: 'RED' },
        ],
      }),
    );
    expect(ladybugField.hidden).toBe(true);
    expect(ladybugCount.disabled).toBe(true);
  });

  it('montre puis cache le mode debug avec Entrée', () => {
    const { keys, debug, screen, receive, welcome } = setUp();
    welcome();

    keys.emit('keydown', { key: 'Enter' });
    receive(sampleFrame('IN_GAME'));

    expect(debug.hidden).toBe(false);
    expect(debug.textContent).toContain('pos: ');
    expect(screen.setDebug).toHaveBeenLastCalledWith(true);

    keys.emit('keydown', { key: 'Enter', preventDefault: vi.fn() });

    expect(debug.hidden).toBe(true);
    expect(screen.setDebug).toHaveBeenLastCalledWith(false);
  });

  it('confirme : le personnage s’écrit à la place de la liste, et « Changer » retire la confirmation', () => {
    const { ready, confirmed, change, chosen, character, enter, receive, sent } = setUp();
    enter();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    receive(sampleLobby({ expectedPlayers: 1 }));
    expect(ready.disabled).toBe(false);
    expect(ready.hidden).toBe(false);
    expect(confirmed.hidden).toBe(true);
    expect(change.hidden).toBe(true);

    ready.emit('click');
    receive(sampleLobby({ players: [{ name: 'joueur-1', character: 'Ladybug', ready: true, organizer: true }] }));
    expect(ready.hidden).toBe(true);
    expect(confirmed.hidden).toBe(false);
    expect(change.hidden).toBe(false);
    expect(character.hidden).toBe(true);
    expect(chosen.hidden).toBe(false);
    expect(chosen.textContent).toBe('Ladybug');
    change.emit('click');

    expect(sent()).toStrictEqual([
      { type: 'ready', ready: true },
      { type: 'ready', ready: false },
    ]);
  });

  it('met l’image à côté de chaque nom, dès que la couleur du fantôme est connue', () => {
    const { portrait, players, enter, receive } = setUp();
    const guest = { name: 'joueur-2', character: 'Krok', ready: true, organizer: false };
    const watcher = { name: 'joueur-3', character: null, ready: false, organizer: false };
    enter();
    receive(sampleLobby({ players: [...sampleLobby().players, guest, watcher] }));
    expect(portrait.replaceChildren).toHaveBeenLastCalledWith('[blue/ladybug-right]');
    expect(players.replaceChildren).toHaveBeenLastCalledWith('[] Krok ✅ prêt', 'Spectateur');

    receive(sampleFrame('PROGRAM_PRESENTATION'));

    expect(players.replaceChildren).toHaveBeenLastCalledWith(expect.stringContaining('+eyesRight+hat] Krok'), 'Spectateur');
  });

  it('cache ma ligne tant que le nombre de joueurs n’est pas choisi', () => {
    const { me, enter, receive } = setUp();
    enter();
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    receive(sampleLobby());
    expect(me.hidden).toBe(true);
    receive(sampleLobby({ expectedPlayers: 2 }));
    expect(me.hidden).toBe(false);
  });

  it('ne laisse pas un spectateur se déclarer prêt', () => {
    const { ready, enter, receive } = setUp();
    enter();
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    receive(sampleLobby({ players: [{ name: 'joueur-1', character: null, ready: false, organizer: true }] }));

    expect(ready.disabled).toBe(true);
  });

  it('annonce au milieu du niveau ce qui se passe entre deux écrans', () => {
    const { announcement, enter, receive } = setUp();
    enter();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    expect(announcement.hidden).toBe(true);

    receive({ ...sampleFrame('GAME_ENDING'), numLevel: 4 });
    expect(announcement.hidden).toBe(false);
    expect(announcement.textContent).toBe('Fin du jeu\nFin du niveau 4');

    setLanguage('en');
    expect(announcement.textContent).toBe('Game over\nEnd of level 4');
    setLanguage('fr');

    receive(sampleFrame('IN_GAME'));
    expect(announcement.hidden).toBe(true);
  });

  it('retire les textes à la perte de la liaison', () => {
    const { announcement, countdown, socket, enter, receive } = setUp();
    enter();
    receive({ ...sampleFrame('LEVEL_STARTING'), opening: 'THREE' });
    socket.emit('close', {});
    expect(countdown.hidden).toBe(true);
    expect(announcement.hidden).toBe(true);
  });

  it('au départ, écrit l’étape que porte l’image : le niveau, « Prêt ? », puis 3, 2, 1', () => {
    const { countdown, announcement, enter, receive } = setUp();
    enter();
    const at = (opening: OpeningStep) => {
      receive({ ...sampleFrame('LEVEL_STARTING'), numLevel: 4, opening });
      return countdown.textContent;
    };

    expect([at('LEVEL'), at('READY'), at('THREE'), at('TWO'), at('ONE')]).toEqual(['Niveau 4', 'Prêt ?', '3', '2', '1']);
    expect(countdown.hidden).toBe(false);
    expect(announcement.hidden).toBe(true);

    receive(sampleFrame('IN_GAME'));
    expect(countdown.hidden).toBe(true);
  });

  it('bloque le lancement pendant le décompte', () => {
    const { start, enter, receive } = setUp();
    enter();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    receive(sampleLobby({ canStart: true }));
    expect(start.disabled).toBe(false);

    receive(sampleLobby({ canStart: true, countdown: 3 }));
    expect(start.disabled).toBe(true);
  });

  it('envoie le nombre, le personnage et le départ', () => {
    const { size, character, notice, start, enter, receive, sent } = setUp();
    enter();
    receive({ type: 'rejected', reason: 'START_IMPOSSIBLE' });
    expect(notice.textContent).toBe('Impossible de lancer la partie');

    size.value = '3';
    size.emit('change');
    character.value = 'Krok';
    character.emit('change');
    character.value = '';
    character.emit('change');
    start.emit('click');

    expect(notice.textContent).toBe('');
    expect(sent()).toStrictEqual([
      { type: 'expectPlayers', count: 3 },
      { type: 'chooseCharacter', character: 'Krok' },
      { type: 'chooseCharacter', character: null },
      { type: 'start' },
    ]);
  });

  it('bloque le bouton après la demande, jusqu’à la réponse', () => {
    const { start, enter, receive } = setUp();
    enter();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    receive(sampleLobby());

    start.emit('click');
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    expect(start.disabled).toBe(true);

    receive({ type: 'rejected', reason: 'START_IMPOSSIBLE' });
    expect(start.disabled).toBe(false);
  });

  it('remet le choix du serveur après un refus', () => {
    const { character, enter, receive } = setUp();
    enter();
    receive(sampleLobby());

    character.value = 'Krok';
    receive({ type: 'rejected', reason: 'CHARACTER_UNAVAILABLE' });

    expect(character.value).toBe('Ladybug');
  });

  it('envoie les flèches pendant la partie', () => {
    const { keys, welcome, receive, sent } = setUp();
    welcome();
    receive(sampleFrame('IN_GAME'));

    keys.emit('keydown', { key: 'ArrowLeft', repeat: false, preventDefault: vi.fn() });

    expect(sent()).toStrictEqual([{ type: 'move', direction: 'LEFT' }]);
  });

  it('confie au dessin le labyrinthe et les images, et rien d’autre', () => {
    const { screen, welcome, receive } = setUp();
    const frame = sampleFrame('IN_GAME');

    welcome();
    receive(frame);

    expect(screen.draw).toHaveBeenCalledExactlyOnceWith(frame, undefined);
  });

  it('fait passer les images et les labyrinthes par le tampon, à leur heure prévue', () => {
    const pushed: Paced[] = [];
    let release: Release = () => undefined;
    const clear = vi.fn();
    const pace: PacerFactory = (given) => {
      release = given;
      return { push: (message) => pushed.push(message), clear, describe: () => 'tampon: 2 image(s)' };
    };
    const { screen, keys, debug, socket, welcome, receive } = setUp('', pace);
    welcome();
    expect(clear).toHaveBeenCalledOnce();
    keys.emit('keydown', { key: 'Enter' });
    const frame = sampleFrame('IN_GAME');

    receive(frame);
    expect(pushed).toStrictEqual([frame]);
    expect(screen.draw).not.toHaveBeenCalled();

    release(frame, 120);
    expect(screen.draw).toHaveBeenCalledExactlyOnceWith(frame, 120);
    expect(debug.textContent).toContain('tampon: 2 image(s)');

    socket.emit('close', {});
    expect(clear).toHaveBeenCalledTimes(2);
  });

  it('jette les images en attente en quittant la partie', () => {
    const clear = vi.fn();
    const pace: PacerFactory = (release) => ({ push: (message) => release(message), clear, describe: () => '' });
    const { confirmYes, keys, enter, receive } = setUp('', pace);
    enter();
    receive(sampleFrame('IN_GAME'));
    clear.mockClear();

    keys.emit('keydown', { key: 'Escape' });
    confirmYes.emit('click');

    expect(clear).toHaveBeenCalledOnce();
  });

  it('fait entendre les sons de chaque image, et les coupe en changeant de partie', () => {
    const { speaker, socket, welcome, receive } = setUp();

    welcome();
    expect(speaker.stop).toHaveBeenCalledOnce();
    const frame = { ...sampleFrame('IN_GAME'), sounds: ['LADYBUG_CHOMP' as const] };
    receive(frame);
    expect(speaker.play).toHaveBeenCalledExactlyOnceWith(['LADYBUG_CHOMP']);

    socket.emit('close', {});
    expect(speaker.stop).toHaveBeenCalledTimes(2);
  });

  it('joue en solo avec les réglages, rejoue, puis revient à la partie commune', () => {
    const { menu, room, lobbyForm, info, countdown, welcome, receive, sent } = setUp();
    const mine = sampleLobby({ expectedPlayers: 1 });
    welcome();
    receive(mine);
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    menu.litLamp.checked = true;
    menu.startLevel.value = '4';

    menu.solo.emit('click', {});
    expect(menu.solo.disabled).toBe(true);
    welcome();
    // une dernière image de l'ancienne partie ne fait pas croire que la nouvelle a été jouée
    receive(sampleFrame('IN_GAME'));
    receive(sampleLobby({ expectedPlayers: 1, countdown: 3 }));
    receive({ ...sampleFrame('LEVEL_STARTING'), opening: 'LEVEL' });

    expect(room.hidden).toBe(true);
    expect(info.textContent).toBe('');
    expect(countdown.hidden).toBe(false);
    expect(menu.solo.textContent).toBe('Solo');

    receive(sampleFrame('IN_GAME'));
    expect(menu.solo.disabled).toBe(true);
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    expect(menu.solo.textContent).toBe('Rejouer');
    expect(menu.solo.disabled).toBe(false);

    menu.solo.emit('click', {});
    welcome();
    expect(menu.solo.textContent).toBe('Solo');

    menu.multiplayer.emit('click', {});
    welcome();
    receive(mine);
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    expect(menu.solo.disabled).toBe(false);
    expect(lobbyForm.hidden).toBe(false);
    const settings = { litLamp: true, startLevel: 4 };
    expect(sent()).toStrictEqual([{ type: 'playSolo', settings }, { type: 'playSolo', settings }, { type: 'leave' }]);
  });

  it('reste dans la partie commune quand le serveur est complet', () => {
    const { menu, lobbyForm, notice, welcome, receive } = setUp();
    welcome();
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    menu.solo.emit('click', {});
    receive({ type: 'rejected', reason: 'SERVER_FULL' });

    expect(notice.textContent).toBe('Serveur complet');
    expect(menu.solo.disabled).toBe(false);
    expect(lobbyForm.hidden).toBe(true);
  });

  it('propose de créer ou rejoindre dans la partie commune, sans salle', () => {
    const { menu, lobbyForm, invite, room, welcome, receive } = setUp();
    expect(lobbyForm.hidden).toBe(true);

    welcome();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    receive(sampleLobby());
    expect(lobbyForm.hidden).toBe(true);
    menu.multiplayer.emit('click', {});

    expect(lobbyForm.hidden).toBe(false);
    expect(invite.hidden).toBe(true);
    expect(room.hidden).toBe(true);
  });

  it('crée une session avec les réglages, et montre son code et son lien', () => {
    const { menu, create, join, lobbyForm, invite, sessionCode, link, room, welcome, receive, sent } = setUp();
    welcome();
    menu.startLevel.value = '2';

    create.emit('click');
    expect(create.disabled).toBe(true);
    expect(join.disabled).toBe(true);
    welcome();
    receive({ type: 'sessionCreated', code: 'K7PM' });
    receive(sampleLobby({ expectedPlayers: 2 }));
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    expect(lobbyForm.hidden).toBe(true);
    expect(invite.hidden).toBe(false);
    expect(sessionCode.textContent).toBe('K7PM');
    expect(link.textContent).toBe('http://pc:8080/?session=K7PM');
    expect(room.hidden).toBe(false);
    receive(sampleFrame('IN_GAME'));
    // la partie lancée, plus personne n'est attendu : le code s'efface
    expect(invite.hidden).toBe(true);

    expect(sent()).toStrictEqual([
      { type: 'createSession', expectedPlayers: 2, settings: { litLamp: false, startLevel: 2 } },
    ]);

    menu.multiplayer.emit('click', {});
    welcome();
    expect(invite.hidden).toBe(true);
    expect(lobbyForm.hidden).toBe(true);
  });

  it('à plusieurs, montre chaque Ladybug à sa couleur avec ses vies', () => {
    const { livesCount, lives, welcome, receive, enter } = setUp();
    welcome();
    enter();
    const playing = sampleFrame('IN_GAME');
    const [cox] = playing.team;

    receive({ ...playing, team: [{ ...cox, leftLifes: 3 }, { ...cox, name: 'Pickle', color: 'GREEN', leftLifes: 0 }] });

    expect(livesCount.textContent).toBe('');
    expect(lives.ariaLabel).toContain('Pickle : ');
    expect(lives.replaceChildren).toHaveBeenLastCalledWith(
      '[red/ladybug-right]',
      '3',
      '[green/ladybug-right]',
      '0',
      '[cyan+eyesRight+hat]',
      '3',
    );
    // les vies des fantômes suivent celles des Ladybug
    expect(lives.ariaLabel).toContain('Krok : 3 vies');
  });

  it('ne montre pas les vies des Ladybug de l’ordinateur', () => {
    const { lives, welcome, receive, enter } = setUp();
    welcome();
    enter();
    const playing = sampleFrame('IN_GAME');
    const [cox] = playing.team;

    receive({ ...playing, team: [{ ...cox, leftLifes: 2 }, { ...cox, name: 'Pickle', leftLifes: 3, countsLives: false }] });

    expect(lives.ariaLabel).toBe('2 vies, Krok : 3 vies');
    expect(lives.replaceChildren).toHaveBeenLastCalledWith('rond', 'rond', '[cyan+eyesRight+hat]', '3');
  });

  it('montre le bandeau pendant la partie : un rond par vie, un nombre au-delà de 5', () => {
    const { hud, hudLevel, hudScore, livesCount, lives, welcome, receive, enter } = setUp();
    welcome();
    enter();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    expect(hud.hidden).toBe(true);

    const playing = sampleFrame('IN_GAME');
    const withLives = (leftLifes: number) => ({ ...playing, numLevel: 2, score: 500, team: [{ ...playing.team[0], leftLifes }] });
    receive(withLives(5));

    expect(hud.hidden).toBe(false);
    expect(hudLevel.textContent).toBe('2');
    expect(hudScore.textContent).toBe('500');
    expect(livesCount.textContent).toBe('');
    expect(lives.ariaLabel).toBe('5 vies, Krok : 3 vies');
    expect(lives.replaceChildren).toHaveBeenLastCalledWith('rond', 'rond', 'rond', 'rond', 'rond', '[cyan+eyesRight+hat]', '3');

    receive(withLives(8));

    expect(livesCount.textContent).toBe('8');
    expect(lives.replaceChildren).toHaveBeenLastCalledWith('rond', '[cyan+eyesRight+hat]', '3');
  });

  it('copie le code et le lien, et le montre par une coche', async () => {
    vi.useFakeTimers();
    const { copy, copyCode, copyLink, notice, welcome, receive, enter } = setUp();
    enter();
    receive({ type: 'sessionCreated', code: 'K7PM' });

    copyCode.emit('click');
    copyLink.emit('click');
    await vi.advanceTimersByTimeAsync(0);

    expect(copy.mock.calls).toStrictEqual([['K7PM'], ['http://pc:8080/?session=K7PM']]);
    expect(copyCode.classList.add).toHaveBeenCalledWith('done');
    expect(copyCode.classList.remove).not.toHaveBeenCalled();
    await vi.advanceTimersByTimeAsync(1500);
    expect(copyCode.classList.remove).toHaveBeenCalledWith('done');

    copy.mockResolvedValue(false);
    welcome();
    copyCode.emit('click');
    await vi.advanceTimersByTimeAsync(0);
    expect(notice.textContent).toContain('Copie impossible');
    vi.useRealTimers();
  });

  it('rejoint avec le code tapé, et reste dans la partie commune s’il est inconnu', () => {
    const { joinForm, code, invite, sessionCode, notice, lobbyForm, welcome, receive, sent } = setUp();
    const preventDefault = vi.fn();
    welcome();
    joinForm.emit('submit', { preventDefault });

    code.value = ' k7pm ';
    joinForm.emit('submit', { preventDefault });
    receive({ type: 'rejected', reason: 'UNKNOWN_SESSION' });

    expect(notice.textContent).toBe('Session inconnue');
    expect(lobbyForm.hidden).toBe(false);
    expect(preventDefault).toHaveBeenCalledTimes(2);

    joinForm.emit('submit', { preventDefault });
    welcome();

    // un invité n'a personne à inviter : le code reste caché
    expect(invite.hidden).toBe(true);
    expect(sessionCode.textContent).toBe('K7PM');
    const wanted = { type: 'joinSession', code: 'K7PM' };
    expect(sent()).toStrictEqual([wanted, wanted]);
  });

  it('suit le lien d’invitation une seule fois', () => {
    const { menu, sessionCode, lobbyForm, welcome, sent } = setUp('?session=k7pm');

    welcome();
    welcome();
    expect(sessionCode.textContent).toBe('K7PM');
    expect(menu.multiplayer.ariaPressed).toBe('true');
    menu.multiplayer.emit('click', {});
    welcome();

    expect(lobbyForm.hidden).toBe(true);
    expect(sent()).toStrictEqual([{ type: 'joinSession', code: 'K7PM' }, { type: 'leave' }]);
  });

  it('signale la perte de la liaison', () => {
    const { socket, lost, start } = setUp();
    expect(lost.hidden).toBe(true);

    socket.emit('close');

    expect(lost.hidden).toBe(false);
    expect(start.disabled).toBe(true);
  });

  it('ne pose plus la question de quitter une fois la liaison perdue', () => {
    const { confirm, socket, keys, pad, enter, receive, sent } = setUp();
    enter();
    receive(sampleFrame('IN_GAME'));
    socket.emit('close');

    keys.emit('keydown', { key: 'Escape' });
    pad.press('VIEW');

    expect(confirm.hidden).toBe(true);
    expect(sent()).toStrictEqual([]);
  });

  it('laisse choisir un personnage à la manette avant d’avoir reçu la salle', () => {
    const { pad, reachable, character, enter, sent } = setUp();
    enter();
    reachable.mockReturnValue([asPadList(character, ['Ladybug', 'Krok'])]);
    // le premier appui ne fait que sélectionner la liste
    pad.press('RIGHT');

    pad.hold({ axes: [1, 0, 0, 0] });

    expect(sent()).toStrictEqual([{ type: 'chooseCharacter', character: 'Ladybug' }]);
  });

  it('réécrit les listes de la salle dans la nouvelle langue', () => {
    const { size, character, enter, receive } = setUp();
    enter();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    receive(sampleLobby());

    onTestFinished(() => setLanguage('fr'));
    setLanguage('en');

    expect(size.replaceChildren.mock.lastCall?.[0]).toBe('0:Choose…');
    expect(character.replaceChildren.mock.lastCall?.at(-1)).toBe(':Watch');
  });
});
