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
/**
 * Recolle les images en différence (protocole 11) : le serveur n'envoie en entier que la
 * première image, puis seulement ce qui a changé. Le reste du navigateur ne voit que des
 * images complètes.
 */
import type { Frame, ServerMessage } from '../protocol/messages';

/** Rend le message à transmettre, ou `null` s'il ne peut pas être lu (delta sans image de départ). */
export type FrameAssembler = (message: ServerMessage) => ServerMessage | null;

export function createFrameAssembler(): FrameAssembler {
  let last: Frame | null = null;
  return (message) => {
    if (message.type === 'layout') {
      last = null; // le serveur renvoie alors une image complète
      return message;
    }
    if (message.type === 'frame') {
      last = message;
      return message;
    }
    if (message.type !== 'frameDelta') {
      return message;
    }
    if (last === null) {
      return null;
    }
    // les sons et les messages de score ne durent qu'une image : absents, ils sont vides
    last = { ...last, sounds: [], scoreMessages: [], ...message, type: 'frame' } as Frame;
    return last;
  };
}
