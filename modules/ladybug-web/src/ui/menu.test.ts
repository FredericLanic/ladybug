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

const shared: MenuState = { connected: true, place: 'shared', pending: false, over: false };
const solo: MenuState = { ...shared, place: 'solo' };
const session: MenuState = { ...shared, place: 'session' };

function setUp() {
  const elements = fakeMenu();
  const changed = vi.fn();
  const actions = { playSolo: vi.fn(), leave: vi.fn() };
  const menu = startMenu(elements as unknown as MenuElements, changed, actions);
  return { ...elements, menu, changed, actions };
}

setLanguage('fr');

describe('menu', () => {
  it('n’ouvre rien à l’arrivée', () => {
    const { menu, multiplayer, settingsView, creditsView } = setUp();

    expect(menu.render(shared)).toBe(false);
    expect(multiplayer.ariaPressed).toBe('false');
    expect(settingsView.hidden).toBe(true);
    expect(creditsView.hidden).toBe(true);
  });

  it('ouvre une rubrique, puis la referme au second clic', () => {
    const { menu, multiplayer, settings, settingsView, changed, actions } = setUp();

    menu.render(shared);
    multiplayer.emit('click', {});
    expect(menu.render(shared)).toBe(true);
    expect(multiplayer.ariaPressed).toBe('true');
    multiplayer.emit('click', {});
    expect(menu.render(shared)).toBe(false);

    settings.emit('click', {});
    menu.render(shared);
    expect(settingsView.hidden).toBe(false);
    settings.emit('click', {});
    menu.render(shared);
    expect(settingsView.hidden).toBe(true);

    expect(changed).toHaveBeenCalledTimes(4);
    expect(actions.leave).not.toHaveBeenCalled();
  });

  it('montre une seule rubrique à la fois', () => {
    const { menu, multiplayer, settings, credits, settingsView, creditsView } = setUp();

    settings.emit('click', {});
    menu.render(shared);
    expect(settings.ariaPressed).toBe('true');

    credits.emit('click', {});
    menu.render(shared);
    expect(creditsView.hidden).toBe(false);
    expect(settingsView.hidden).toBe(true);
    expect(credits.ariaPressed).toBe('true');

    multiplayer.emit('click', {});
    expect(menu.render(shared)).toBe(true);
    expect(creditsView.hidden).toBe(true);
  });

  it('referme la rubrique avec « retour », sans rien faire si aucune n’est ouverte', () => {
    const { menu, credits, creditsView, changed, actions } = setUp();

    menu.render(shared);
    menu.back();
    expect(changed).not.toHaveBeenCalled();

    credits.emit('click', {});
    menu.back();
    menu.render(shared);
    expect(creditsView.hidden).toBe(true);
    expect(actions.leave).not.toHaveBeenCalled();
  });

  it('referme sans quitter la partie avec « fermer »', () => {
    const { menu, actions } = setUp();

    menu.render(session);
    menu.render(shared);
    menu.close();

    expect(menu.render(shared)).toBe(false);
    expect(actions.leave).not.toHaveBeenCalled();
  });

  it('ouvre le multijoueur en session', () => {
    const { menu, solo: button, multiplayer } = setUp();

    expect(menu.render(session)).toBe(true);
    expect(multiplayer.ariaPressed).toBe('true');
    expect(button.disabled).toBe(false);
  });

  it('quitte la session au second clic sur « Multijoueur », ou avec « retour »', () => {
    const { menu, multiplayer, actions } = setUp();

    menu.render(session);
    multiplayer.emit('click', {});
    expect(actions.leave).toHaveBeenCalledOnce();
    expect(menu.render(shared)).toBe(false);

    menu.render(session);
    menu.back();
    expect(actions.leave).toHaveBeenCalledTimes(2);
  });

  it('quitte la session pour une autre rubrique, qui reste ouverte', () => {
    const { menu, settings, settingsView, actions } = setUp();

    menu.render(session);
    settings.emit('click', {});

    expect(actions.leave).toHaveBeenCalledOnce();
    menu.render(shared);
    expect(settingsView.hidden).toBe(false);
  });

  it('demande une partie solo sans quitter d’abord, et referme la rubrique', () => {
    const { menu, solo: button, settings, settingsView, actions } = setUp();

    menu.render(session);
    settings.emit('click', {});
    actions.leave.mockClear();
    button.emit('click', {});
    menu.render(shared);

    expect(settingsView.hidden).toBe(true);
    expect(actions.playSolo).toHaveBeenCalledOnce();
    expect(actions.leave).not.toHaveBeenCalled();
  });

  it('quitte le solo pour le multijoueur, pas pour les paramètres', () => {
    const { menu, solo: button, multiplayer, settings, actions } = setUp();

    menu.render(solo);
    expect(button.ariaPressed).toBe('true');
    expect(button.disabled).toBe(true);
    settings.emit('click', {});
    expect(actions.leave).not.toHaveBeenCalled();

    multiplayer.emit('click', {});
    expect(actions.leave).toHaveBeenCalledOnce();
  });

  it('propose de rejouer une partie solo finie', () => {
    const { menu, solo: button } = setUp();

    menu.render({ ...solo, over: true });

    expect(button.textContent).toBe('Rejouer');
    expect(button.disabled).toBe(false);
  });

  it('bloque « Solo » sans serveur ou en attendant sa réponse', () => {
    const { menu, solo: button } = setUp();

    menu.render({ ...shared, connected: false });
    expect(button.disabled).toBe(true);
    menu.render({ ...solo, over: true, pending: true });
    expect(button.disabled).toBe(true);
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
