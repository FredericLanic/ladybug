import { describe, expect, it, vi } from 'vitest';

import type { ServerMessage } from '../protocol/messages';
import type { KeyTarget } from '../input/keyboard';
import type { SocketLike } from '../net/connection';
import { fakeTarget } from '../testing/fake-target';
import { sampleFrame } from '../testing/sample-frame';
import { startPage, type PageElements } from './page';

function setUp() {
  const socket = { ...fakeTarget(), send: vi.fn() };
  const keys = fakeTarget();
  const info = { textContent: '' };
  const notice = { textContent: '' };
  const character = { value: '', disabled: false, replaceChildren: vi.fn() };
  const start = { ...fakeTarget(), disabled: false };
  const debug = { textContent: '', hidden: true };
  const elements = { info, notice, character, start, debug, newOption: (name: string) => name };
  const screen = { draw: vi.fn(), setDebug: vi.fn() };
  startPage(elements as unknown as PageElements, socket as unknown as SocketLike, keys as unknown as KeyTarget, screen);
  const receive = (message: ServerMessage) => socket.emit('message', { data: JSON.stringify(message) });
  const welcome = () => receive({ type: 'welcome', protocolVersion: 1, playerName: 'joueur-1' });
  const sent = () => socket.send.mock.calls.map(([text]) => JSON.parse(text));
  return { socket, keys, info, notice, character, start, debug, screen, receive, welcome, sent };
}

describe('page', () => {
  it('commence en attente, sans pouvoir lancer de partie', () => {
    const { info, start, character } = setUp();

    expect(info.textContent).toBe('Connexion au serveur…');
    expect(start.disabled).toBe(true);
    expect(character.disabled).toBe(true);
    expect(character.value).toBe('Ladybug');
  });

  it('ne refait la liste des personnages que lorsqu’elle change', () => {
    const { character, start, welcome, receive } = setUp();

    welcome();
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    character.value = 'Blinky';
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    expect(start.disabled).toBe(false);
    expect(character.replaceChildren).toHaveBeenCalledTimes(2);
    expect(character.replaceChildren).toHaveBeenLastCalledWith('Ladybug', 'Blinky');
    expect(character.value).toBe('Blinky');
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

  it('choisit le personnage puis lance la partie', () => {
    const { notice, start, welcome, receive, sent } = setUp();
    welcome();
    receive({ type: 'rejected', reason: 'Impossible de lancer la partie' });
    expect(notice.textContent).toBe('Impossible de lancer la partie');

    start.emit('click');

    expect(notice.textContent).toBe('');
    expect(sent()).toStrictEqual([{ type: 'chooseCharacter', character: 'Ladybug' }, { type: 'start' }]);
  });

  it('bloque le bouton après la demande, jusqu’à un refus', () => {
    const { start, welcome, receive } = setUp();
    welcome();
    receive(sampleFrame('PROGRAM_PRESENTATION'));

    start.emit('click');
    receive(sampleFrame('PROGRAM_PRESENTATION'));
    expect(start.disabled).toBe(true);

    receive({ type: 'rejected', reason: 'Impossible de lancer la partie' });
    expect(start.disabled).toBe(false);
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
