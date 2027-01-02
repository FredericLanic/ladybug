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

import { NEW_SESSION, type Session } from '../game/session';
import { fakeTarget } from '../testing/fake-target';
import { sampleLobby } from '../testing/sample-lobby';
import { createInvite, type InviteElements } from './invite';

function setUp(copied: boolean) {
  const button = () => ({ ...fakeTarget(), classList: { add: vi.fn(), remove: vi.fn() } });
  const elements = {
    invite: { hidden: false },
    sessionCode: { textContent: '' },
    link: { textContent: '' },
    copyCode: button(),
    copyLink: button(),
    copy: vi.fn().mockResolvedValue(copied),
  };
  const copyFailed = vi.fn();
  const invite = createInvite(elements as unknown as InviteElements, 'http://pc:8080', copyFailed);
  return { elements, invite, copyFailed };
}

const organizing: Session = { ...NEW_SESSION, place: 'session', code: 'K7PM', playerName: 'joueur-1', lobby: sampleLobby() };

describe('invitation', () => {
  it('montre le code et le lien à l’organisateur sous « Multijoueur »', () => {
    const { elements, invite } = setUp(true);

    invite.show(organizing, true);

    expect(elements.invite.hidden).toBe(false);
    expect(elements.link.textContent).toBe('http://pc:8080/?session=K7PM');
    invite.show(organizing, false);
    expect(elements.invite.hidden).toBe(true);
  });

  it('signale une copie refusée', async () => {
    const { elements, copyFailed } = setUp(false);

    elements.copyCode.emit('click');
    await Promise.resolve();

    expect(copyFailed).toHaveBeenCalledOnce();
    expect(elements.copyCode.classList.add).not.toHaveBeenCalled();
  });
});
