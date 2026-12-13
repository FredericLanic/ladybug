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
import { vi } from 'vitest';

import { fakeTarget } from './fake-target';

/** Pour les tests : les éléments du menu, sans navigateur. */
export function fakeMenu() {
  const button = () => ({ ...fakeTarget(), ariaPressed: '' });
  return {
    solo: { ...button(), disabled: false, textContent: 'Solo' },
    multiplayer: { ...button(), disabled: false },
    settings: { ...button(), disabled: false },
    credits: button(),
    quit: { ...fakeTarget(), hidden: false, disabled: false },
    settingsView: { hidden: false },
    creditsView: { hidden: false },
    litLamp: { ...fakeTarget(), checked: false },
    startLevel: { ...fakeTarget(), value: '1', replaceChildren: vi.fn() },
    newOption: (value: string, label: string) => `${value}:${label}`,
  };
}
