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

import { copyText, type CopyPage } from './copy';

function setUp(accepted = true) {
  const field = { value: '', select: vi.fn(), remove: vi.fn() };
  const page = { createElement: () => field, body: { append: vi.fn() }, execCommand: vi.fn(() => accepted) };
  return { field, page: page as unknown as CopyPage, execCommand: page.execCommand };
}

describe('copie', () => {
  it('confie le texte au presse-papiers du navigateur', async () => {
    const writeText = vi.fn().mockResolvedValue(undefined);
    const { page, execCommand } = setUp();

    await expect(copyText('6EWD', { writeText }, page)).resolves.toBe(true);

    expect(writeText).toHaveBeenCalledWith('6EWD');
    expect(execCommand).not.toHaveBeenCalled();
  });

  it('copie à l’ancienne sans presse-papiers, puis retire le champ', async () => {
    const { field, page, execCommand } = setUp();

    await expect(copyText('6EWD', undefined, page)).resolves.toBe(true);

    expect(field.value).toBe('6EWD');
    expect(field.select).toHaveBeenCalled();
    expect(execCommand).toHaveBeenCalledWith('copy');
    expect(field.remove).toHaveBeenCalled();
  });

  it('copie à l’ancienne quand le presse-papiers refuse, et dit l’échec', async () => {
    const writeText = vi.fn().mockRejectedValue(new Error('refusé'));
    const { page } = setUp(false);

    await expect(copyText('6EWD', { writeText }, page)).resolves.toBe(false);
  });
});
