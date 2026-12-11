import { describe, expect, it, vi } from 'vitest';

import type { ServerMessage } from '../protocol/messages';
import type { KeyTarget } from '../input/keyboard';
import type { SocketLike } from '../net/connection';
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
  const players = { textContent: '' };
  const size = choice();
  const character = choice();
  const start = { ...fakeTarget(), disabled: false };
  const debug = { textContent: '', hidden: true };
  const newOption = (value: string, label: string) => `${value}:${label}`;
  const elements = { info, notice, room, players, size, character, start, debug, newOption };
  const screen = { draw: vi.fn(), setDebug: vi.fn() };
  startPage(elements as unknown as PageElements, socket as unknown as SocketLike, keys as unknown as KeyTarget, screen);
  const receive = (message: ServerMessage) => socket.emit('message', { data: JSON.stringify(message) });
  const welcome = () => receive({ type: 'welcome', protocolVersion: 1, playerName: 'joueur-1' });
  const sent = () => socket.send.mock.calls.map(([text]) => JSON.parse(text));
  return { socket, keys, info, notice, room, players, size, character, start, debug, screen, receive, welcome, sent };
}

describe('page', () => {
  it('commence en attente, sans pouvoir lancer de partie', () => {
    const { info, start, character, size, room } = setUp();

    expect(info.textContent).toBe('Connexion au serveur…');
    expect(room.hidden).toBe(true);
    expect(start.disabled).toBe(true);
    expect(size.disabled).toBe(true);
    expect(character.disabled).toBe(true);
  });

  it('montre la salle et ne refait les listes qu’avec elle', () => {
    const { room, players, size, character, start, welcome, receive } = setUp();

    welcome();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    receive(sampleLobby({ expectedPlayers: 2 }));
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    expect(room.hidden).toBe(false);
    expect(players.textContent).toBe('joueur-1 (toi) : Ladybug');
    expect(size.disabled).toBe(false);
    expect(size.value).toBe('2');
    expect(size.replaceChildren).toHaveBeenCalledExactlyOnceWith('0:Choisir…', '1:1', '2:2', '3:3', '4:4');
    expect(character.value).toBe('Ladybug');
    expect(character.replaceChildren).toHaveBeenCalledExactlyOnceWith('Ladybug:Ladybug', 'Blinky:Blinky', ':Regarder');
    expect(start.disabled).toBe(false);
  });

  it('ne laisse régler la salle qu’à l’organisateur', () => {
    const { size, start, character, welcome, receive } = setUp();
    welcome();
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    receive(sampleLobby({ players: [{ name: 'joueur-1', character: null, ready: false, organizer: false }] }));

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

    keys.emit('keydown', { key: 'Enter' });

    expect(debug.hidden).toBe(true);
    expect(screen.setDebug).toHaveBeenLastCalledWith(false);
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

  it('signale la perte de la liaison', () => {
    const { socket, notice, start } = setUp();

    socket.emit('close');

    expect(notice.textContent).toContain('Connexion perdue');
    expect(start.disabled).toBe(true);
  });
});
