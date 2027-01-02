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

import { fakeTarget } from '../testing/fake-target';
import { createQuitQuestion, type QuitQuestionElements } from './quit-question';

function setUp(mayAsk: boolean) {
  const elements = { confirm: { hidden: true }, confirmYes: { ...fakeTarget(), focus: vi.fn() }, confirmNo: fakeTarget() };
  const quit = vi.fn();
  const question = createQuitQuestion(elements as unknown as QuitQuestionElements, () => mayAsk, quit);
  return { elements, question, quit };
}

describe('question « Quitter ? »', () => {
  it('ne se pose pas sans partie à quitter', () => {
    const { question } = setUp(false);

    question.ask();

    expect(question.isOpen()).toBe(false);
  });

  it('se retire avec « Non », sans quitter', () => {
    const { elements, question, quit } = setUp(true);
    question.ask();
    expect(elements.confirmYes.focus).toHaveBeenCalledOnce();

    elements.confirmNo.emit('click');

    expect(question.isOpen()).toBe(false);
    expect(quit).not.toHaveBeenCalled();
  });

  it('quitte avec « Oui »', () => {
    const { elements, question, quit } = setUp(true);
    question.ask();

    elements.confirmYes.emit('click');

    expect(question.isOpen()).toBe(false);
    expect(quit).toHaveBeenCalledOnce();
  });
});
