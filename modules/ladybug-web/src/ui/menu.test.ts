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
import { describe, expect, it, vi } from 'vitest';

import { fakeMenu } from '../testing/fake-menu';
import { startMenu, type MenuElements, type MenuState } from './menu';

const shared: MenuState = { connected: true, place: 'shared', pending: false, over: false, locked: false };
const solo: MenuState = { ...shared, place: 'solo' };
const session: MenuState = { ...shared, place: 'session' };

function setUp() {
  const elements = fakeMenu();
  const changed = vi.fn();
  const actions = { playSolo: vi.fn(), leave: vi.fn(), settingsChanged: vi.fn() };
  const menu = startMenu(elements as unknown as MenuElements, changed, actions);
  return { ...elements, menu, changed, actions };
}

setLanguage('fr');

describe('menu', () => {
  it('ouvre le multijoueur à l’arrivée', () => {
    const { menu, multiplayer, settingsView, creditsView } = setUp();

    expect(menu.render(shared)).toBe(true);
    expect(multiplayer.ariaPressed).toBe('true');
    expect(settingsView.hidden).toBe(true);
    expect(creditsView.hidden).toBe(true);
  });

  it('ferme et bloque les paramètres quand ils ne se changent pas', () => {
    const { menu, settings, settingsView } = setUp();
    settings.emit('click', {});
    menu.render(shared);
    expect(settings.disabled).toBe(false);

    expect(menu.render({ ...shared, locked: true })).toBe(true);
    expect(settings.disabled).toBe(true);
    expect(settingsView.hidden).toBe(true);
  });

  it('montre une seule rubrique à la fois', () => {
    const { menu, multiplayer, settings, credits, settingsView, creditsView, changed } = setUp();

    settings.emit('click', {});
    expect(menu.render(shared)).toBe(false);
    expect(settingsView.hidden).toBe(false);
    expect(settings.ariaPressed).toBe('true');
    expect(multiplayer.ariaPressed).toBe('false');

    credits.emit('click', {});
    menu.render(shared);
    expect(creditsView.hidden).toBe(false);
    expect(settingsView.hidden).toBe(true);
    expect(credits.ariaPressed).toBe('true');

    multiplayer.emit('click', {});
    expect(menu.render(shared)).toBe(true);
    expect(changed).toHaveBeenCalledTimes(3);
  });

  it('demande une partie solo et le départ, depuis n’importe quelle rubrique', () => {
    const { menu, solo: button, quit, settings, settingsView, actions } = setUp();

    settings.emit('click', {});
    button.emit('click', {});
    menu.render(shared);
    expect(settingsView.hidden).toBe(true);
    expect(actions.playSolo).toHaveBeenCalledOnce();

    quit.emit('click', {});
    expect(actions.leave).toHaveBeenCalledOnce();
  });

  it('ne propose « Quitter » que dans sa partie, sans salle ni multijoueur', () => {
    const { menu, solo: button, multiplayer, quit } = setUp();

    menu.render(shared);
    expect(quit.hidden).toBe(true);
    expect(button.disabled).toBe(false);
    expect(multiplayer.disabled).toBe(false);

    expect(menu.render(solo)).toBe(false);
    expect(quit.hidden).toBe(false);
    expect(quit.disabled).toBe(false);
    expect(button.ariaPressed).toBe('true');
    expect(button.disabled).toBe(true);
    expect(multiplayer.disabled).toBe(true);
    expect(multiplayer.ariaPressed).toBe('false');
  });

  it('garde le multijoueur ouvert en session, avec « Quitter » et sans « Solo »', () => {
    const { menu, solo: button, multiplayer, quit } = setUp();

    expect(menu.render(session)).toBe(true);
    expect(quit.hidden).toBe(false);
    expect(button.disabled).toBe(true);
    expect(multiplayer.disabled).toBe(false);
    expect(multiplayer.ariaPressed).toBe('true');
  });

  it('signale un réglage changé', () => {
    const { litLamp, startLevel, actions } = setUp();

    litLamp.emit('change');
    startLevel.emit('change');

    expect(actions.settingsChanged).toHaveBeenCalledTimes(2);
  });

  it('propose de rejouer une partie solo finie', () => {
    const { menu, solo: button } = setUp();

    menu.render({ ...solo, over: true });

    expect(button.textContent).toBe('Rejouer');
    expect(button.disabled).toBe(false);
  });

  it('bloque les boutons sans serveur ou en attendant sa réponse', () => {
    const { menu, solo: button, quit } = setUp();

    menu.render({ ...shared, connected: false });
    expect(button.disabled).toBe(true);
    menu.render({ ...solo, over: true, pending: true });
    expect(button.disabled).toBe(true);
    expect(quit.disabled).toBe(true);
  });

  it('rend les réglages choisis', () => {
    const { menu, litLamp, startLevel } = setUp();

    litLamp.checked = true;
    startLevel.value = '12';

    expect(menu.settings()).toStrictEqual({ litLamp: true, startLevel: 12 });
  });

  it('propose les niveaux de départ de 1 à 30', () => {
    const { startLevel } = setUp();

    const options = startLevel.replaceChildren.mock.calls[0];
    expect(options).toHaveLength(30);
    expect([options[0], options[29]]).toStrictEqual(['1:1', '30:30']);
  });
});
