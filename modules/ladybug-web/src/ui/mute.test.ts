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

import { fakeTarget } from '../testing/fake-target';
import { startMute, type MuteButton } from './mute';

function fakeStorage(saved: string | null) {
  const storage = { getItem: vi.fn(() => saved), setItem: vi.fn() };
  return { storage, open: () => storage as unknown as Storage };
}

const fakeButton = () => ({ ...fakeTarget(), textContent: '', title: '', ariaLabel: '' as string | null });

setLanguage('fr');

describe('bouton du son', () => {
  it('coupe puis remet le son, et retient le choix', () => {
    const button = fakeButton();
    const { storage, open } = fakeStorage(null);
    const apply = vi.fn();
    startMute(button as unknown as MuteButton, open, apply);
    expect(button.textContent).toBe('🔊');

    button.emit('click');
    expect(apply).toHaveBeenLastCalledWith(true);
    expect(storage.setItem).toHaveBeenLastCalledWith('ladybug.muted', 'true');
    expect(button.ariaLabel).toBe('Remettre le son');

    button.emit('click');
    expect(apply).toHaveBeenLastCalledWith(false);
    expect(button.title).toBe('Couper le son');
  });

  it('reprend le choix de la visite précédente', () => {
    const button = fakeButton();
    const apply = vi.fn();
    startMute(button as unknown as MuteButton, fakeStorage('true').open, apply);
    expect(apply).toHaveBeenCalledWith(true);
    expect(button.textContent).toBe('🔇');
  });

  it('marche même si le stockage est interdit', () => {
    const button = fakeButton();
    const apply = vi.fn();
    startMute(button as unknown as MuteButton, () => {
      throw new Error('interdit');
    }, apply);
    button.emit('click');
    expect(apply).toHaveBeenLastCalledWith(true);
  });
});
