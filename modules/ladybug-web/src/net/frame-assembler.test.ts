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
import { describe, expect, it } from 'vitest';

import type { FrameDelta, ServerMessage } from '../protocol/messages';
import { sampleFrame } from '../testing/sample-frame';
import { createFrameAssembler } from './frame-assembler';

const delta = (fields: Partial<FrameDelta> = {}): FrameDelta => ({ type: 'frameDelta', layoutVersion: 2, ...fields });

describe('assemblage des images en différence', () => {
  it('laisse passer les autres messages et les images complètes', () => {
    const assemble = createFrameAssembler();
    const frame = sampleFrame('IN_GAME');
    const notice: ServerMessage = { type: 'notice', code: 'GHOST_RETURNED' };

    expect(assemble(notice)).toBe(notice);
    expect(assemble(frame)).toBe(frame);
  });

  it('recolle les champs changés sur la dernière image', () => {
    const assemble = createFrameAssembler();
    const frame = sampleFrame('IN_GAME');
    assemble(frame);

    const result = assemble(delta({ score: 900, contents: [] }));

    expect(result).toEqual({ ...frame, type: 'frame', score: 900, contents: [], sounds: [], scoreMessages: [] });
  });

  it('garde la dernière image comme base de la suivante', () => {
    const assemble = createFrameAssembler();
    assemble(sampleFrame('IN_GAME'));
    assemble(delta({ score: 900 }));

    const result = assemble(delta({ numLevel: 7 }));

    expect(result).toMatchObject({ type: 'frame', score: 900, numLevel: 7 });
  });

  it('vide les sons et les messages de score quand le delta n’en porte pas', () => {
    const assemble = createFrameAssembler();
    const frame = { ...sampleFrame('IN_GAME'), sounds: ['GHOST_EATEN' as const] };
    assemble(frame);

    expect(assemble(delta({}))).toMatchObject({ sounds: [], scoreMessages: [] });
    expect(assemble(delta({ sounds: ['GHOST_EATEN'] }))).toMatchObject({ sounds: ['GHOST_EATEN'] });
  });

  it('ignore un delta reçu sans image de départ', () => {
    const assemble = createFrameAssembler();

    expect(assemble(delta({ score: 900 }))).toBeNull();
  });

  it('oublie l’image après un nouveau labyrinthe', () => {
    const assemble = createFrameAssembler();
    assemble(sampleFrame('IN_GAME'));
    const layout = { type: 'layout', layoutVersion: 3 } as ServerMessage;

    expect(assemble(layout)).toBe(layout);
    expect(assemble(delta({ score: 900 }))).toBeNull();
  });
});
