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

import { fakeMenu } from '../testing/fake-menu';
import { startMenu, type MenuElements } from './menu';

function setUp() {
  const elements = fakeMenu();
  const changed = vi.fn();
  const menu = startMenu(elements as unknown as MenuElements, changed);
  return { ...elements, menu, changed };
}

describe('menu', () => {
  it('ouvre le multijoueur à l’arrivée, et la salle seulement en attente', () => {
    const { menu, multiplayer, settingsView, creditsView } = setUp();

    expect(menu.render(false)).toBe(false);
    expect(menu.render(true)).toBe(true);
    expect(multiplayer.ariaPressed).toBe('true');
    expect(settingsView.hidden).toBe(true);
    expect(creditsView.hidden).toBe(true);
  });

  it('montre une seule rubrique à la fois', () => {
    const { menu, multiplayer, settings, credits, settingsView, creditsView, changed } = setUp();

    settings.emit('click', {});
    expect(menu.render(true)).toBe(false);
    expect(settingsView.hidden).toBe(false);
    expect(settings.ariaPressed).toBe('true');
    expect(multiplayer.ariaPressed).toBe('false');

    credits.emit('click', {});
    menu.render(true);
    expect(creditsView.hidden).toBe(false);
    expect(settingsView.hidden).toBe(true);
    expect(credits.ariaPressed).toBe('true');

    multiplayer.emit('click', {});
    expect(menu.render(true)).toBe(true);
    expect(changed).toHaveBeenCalledTimes(3);
  });

  it('propose les niveaux de départ de 1 à 30', () => {
    const { startLevel } = setUp();

    const options = startLevel.replaceChildren.mock.calls[0];
    expect(options).toHaveLength(30);
    expect([options[0], options[29]]).toStrictEqual(['1:1', '30:30']);
  });
});
