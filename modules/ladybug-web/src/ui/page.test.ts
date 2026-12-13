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
import { describe, expect, it, vi } from 'vitest';

import type { ServerMessage } from '../protocol/messages';
import type { KeyTarget } from '../input/keyboard';
import type { SocketLike } from '../net/connection';
import { fakeMenu } from '../testing/fake-menu';
import { fakeTarget } from '../testing/fake-target';
import { sampleFrame } from '../testing/sample-frame';
import { sampleLobby } from '../testing/sample-lobby';
import { startPage, type PageElements } from './page';

function setUp() {
  const socket = { ...fakeTarget(), send: vi.fn() };
  const keys = fakeTarget();
  const info = { textContent: '' };
  const notice = { textContent: '' };
  const choice = () => ({ ...fakeTarget(), value: '', disabled: false, replaceChildren: vi.fn() });
  const room = { hidden: false };
  const menu = fakeMenu();
  const players = { replaceChildren: vi.fn() };
  const portrait = { replaceChildren: vi.fn() };
  const sizeField = { hidden: false };
  const size = choice();
  const character = { ...choice(), hidden: false };
  const start = { ...fakeTarget(), disabled: false, hidden: false };
  const ready = { ...fakeTarget(), disabled: false, hidden: false };
  const me = { hidden: false };
  const chosen = { textContent: '', hidden: false };
  const confirmed = { hidden: false };
  const change = { ...fakeTarget(), hidden: false };
  const countdown = { textContent: '', hidden: false };
  const debug = { textContent: '', hidden: true };
  const newOption = (value: string, label: string) => `${value}:${label}`;
  const newPortrait = (layers: string[]) => `[${layers.join('+')}]`;
  const newLine = (...parts: string[]) => parts.join(' ');
  const elements = { info, notice, menu, room, me, chosen, confirmed, change, countdown, players, sizeField, size, character, ready, start, debug, newOption, portrait, newPortrait, newLine };
  const screen = { draw: vi.fn(), setDebug: vi.fn() };
  startPage(elements as unknown as PageElements, socket as unknown as SocketLike, keys as unknown as KeyTarget, screen);
  const receive = (message: ServerMessage) => socket.emit('message', { data: JSON.stringify(message) });
  const welcome = () => receive({ type: 'welcome', protocolVersion: 2, playerName: 'joueur-1' });
  const sent = () => socket.send.mock.calls.map(([text]) => JSON.parse(text));
  return { portrait, socket, keys, info, notice, menu, room, me, chosen, confirmed, change, countdown, players, sizeField, size, character, ready, start, debug, screen, receive, welcome, sent };
}

describe('page', () => {
  it('cache la salle sous les autres rubriques', () => {
    const { menu, room, welcome, receive } = setUp();
    welcome();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    expect(room.hidden).toBe(false);

    menu.credits.emit('click', {});
    expect(room.hidden).toBe(true);
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    expect(room.hidden).toBe(true);

    menu.multiplayer.emit('click', {});
    expect(room.hidden).toBe(false);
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
    const { room, players, sizeField, size, character, start, welcome, receive } = setUp();

    welcome();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    receive(sampleLobby({ expectedPlayers: 2 }));
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    expect(room.hidden).toBe(false);
    expect(players.replaceChildren).toHaveBeenLastCalledWith();
    expect(size.disabled).toBe(false);
    expect(size.value).toBe('2');
    expect(size.replaceChildren).toHaveBeenCalledExactlyOnceWith('0:Choisir…', '1:1', '2:2', '3:3', '4:4');
    expect(character.value).toBe('Ladybug');
    expect(character.replaceChildren).toHaveBeenCalledExactlyOnceWith('Ladybug:Ladybug', 'Blinky:Blinky', ':Regarder');
    expect(start.disabled).toBe(false);
    expect(sizeField.hidden).toBe(false);
    expect(start.hidden).toBe(false);
  });

  it('ne montre le réglage et le départ qu’à l’organisateur', () => {
    const { sizeField, size, start, character, welcome, receive } = setUp();
    welcome();
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    receive(sampleLobby({ players: [{ name: 'joueur-1', character: null, ready: false, organizer: false }] }));

    expect(sizeField.hidden).toBe(true);
    expect(start.hidden).toBe(true);
    expect(size.disabled).toBe(true);
    expect(start.disabled).toBe(true);
    expect(character.disabled).toBe(false);
    expect(character.value).toBe('');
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
    const { ready, confirmed, change, chosen, character, welcome, receive, sent } = setUp();
    welcome();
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
    const { portrait, players, welcome, receive } = setUp();
    const guest = { name: 'joueur-2', character: 'Blinky', ready: true, organizer: false };
    const watcher = { name: 'joueur-3', character: null, ready: false, organizer: false };
    welcome();
    receive(sampleLobby({ players: [...sampleLobby().players, guest, watcher] }));
    expect(portrait.replaceChildren).toHaveBeenLastCalledWith('[ladybug+ladybugLogo]');
    expect(players.replaceChildren).toHaveBeenLastCalledWith('[] Blinky ✅ prêt', 'Spectateur');

    receive(sampleFrame('PROGRAM_PRESENTATION'));

    expect(players.replaceChildren).toHaveBeenLastCalledWith(expect.stringContaining('+eyesRight+hat] Blinky'), 'Spectateur');
  });

  it('cache ma ligne tant que le nombre de joueurs n’est pas choisi', () => {
    const { me, welcome, receive } = setUp();
    welcome();
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    receive(sampleLobby());
    expect(me.hidden).toBe(true);
    receive(sampleLobby({ expectedPlayers: 2 }));
    expect(me.hidden).toBe(false);
  });

  it('ne laisse pas un spectateur se déclarer prêt', () => {
    const { ready, welcome, receive } = setUp();
    welcome();
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    receive(sampleLobby({ players: [{ name: 'joueur-1', character: null, ready: false, organizer: true }] }));

    expect(ready.disabled).toBe(true);
  });

  it('bloque le lancement pendant le décompte', () => {
    const { countdown, start, welcome, receive } = setUp();
    welcome();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    receive(sampleLobby());
    expect(countdown.hidden).toBe(true);

    receive(sampleLobby({ countdown: 3 }));

    expect(countdown.hidden).toBe(false);
    expect(countdown.textContent).toBe('3');
    expect(start.disabled).toBe(true);
  });

  it('envoie le nombre, le personnage et le départ', () => {
    const { size, character, notice, start, welcome, receive, sent } = setUp();
    welcome();
    receive({ type: 'rejected', reason: 'Impossible de lancer la partie' });
    expect(notice.textContent).toBe('Impossible de lancer la partie');

    size.value = '3';
    size.emit('change');
    character.value = 'Blinky';
    character.emit('change');
    character.value = '';
    character.emit('change');
    start.emit('click');

    expect(notice.textContent).toBe('');
    expect(sent()).toStrictEqual([
      { type: 'expectPlayers', count: 3 },
      { type: 'chooseCharacter', character: 'Blinky' },
      { type: 'chooseCharacter', character: null },
      { type: 'start' },
    ]);
  });

  it('bloque le bouton après la demande, jusqu’à la réponse', () => {
    const { start, welcome, receive } = setUp();
    welcome();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    receive(sampleLobby());

    start.emit('click');
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    expect(start.disabled).toBe(true);

    receive({ type: 'rejected', reason: 'Impossible de lancer la partie' });
    expect(start.disabled).toBe(false);
  });

  it('remet le choix du serveur après un refus', () => {
    const { character, welcome, receive } = setUp();
    welcome();
    receive(sampleLobby());

    character.value = 'Blinky';
    receive({ type: 'rejected', reason: 'Personnage indisponible' });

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

    expect(screen.draw).toHaveBeenCalledExactlyOnceWith(frame);
  });

  it('joue en solo avec les réglages, rejoue, puis revient à la partie commune', () => {
    const { menu, room, info, countdown, welcome, receive, sent } = setUp();
    const mine = sampleLobby({ expectedPlayers: 1 });
    welcome();
    receive(mine);
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    menu.litLamp.checked = true;
    menu.startLevel.value = '4';

    menu.solo.emit('click', {});
    expect(menu.solo.disabled).toBe(true);
    expect(menu.quit.hidden).toBe(true);
    welcome();
    // une dernière image de l'ancienne partie ne fait pas croire que la nouvelle a été jouée
    receive(sampleFrame('IN_GAME'));
    receive(sampleLobby({ expectedPlayers: 1, countdown: 3 }));
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    expect(room.hidden).toBe(true);
    expect(info.textContent).toBe('');
    expect(countdown.hidden).toBe(false);
    expect(menu.quit.hidden).toBe(false);
    expect(menu.solo.textContent).toBe('Solo');

    receive(sampleFrame('IN_GAME'));
    expect(menu.solo.disabled).toBe(true);
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    expect(menu.solo.textContent).toBe('Rejouer');
    expect(menu.solo.disabled).toBe(false);

    menu.solo.emit('click', {});
    welcome();
    expect(menu.solo.textContent).toBe('Solo');

    menu.quit.emit('click', {});
    expect(menu.quit.disabled).toBe(true);
    welcome();
    receive(mine);
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    expect(menu.quit.hidden).toBe(true);
    expect(menu.solo.disabled).toBe(false);
    expect(room.hidden).toBe(false);
    const settings = { litLamp: true, startLevel: 4 };
    expect(sent()).toStrictEqual([{ type: 'playSolo', settings }, { type: 'playSolo', settings }, { type: 'leave' }]);
  });

  it('reste dans la partie commune quand le serveur est complet', () => {
    const { menu, room, notice, welcome, receive } = setUp();
    welcome();
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    menu.solo.emit('click', {});
    receive({ type: 'rejected', reason: 'Serveur complet' });

    expect(notice.textContent).toBe('Serveur complet');
    expect(menu.quit.hidden).toBe(true);
    expect(menu.solo.disabled).toBe(false);
    expect(room.hidden).toBe(false);
  });

  it('signale la perte de la liaison', () => {
    const { socket, notice, start } = setUp();

    socket.emit('close');

    expect(notice.textContent).toContain('Connexion perdue');
    expect(start.disabled).toBe(true);
  });
});
