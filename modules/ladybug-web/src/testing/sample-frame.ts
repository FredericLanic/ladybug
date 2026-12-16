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
/** Pour les tests : une image de partie, tirée du fichier de référence du protocole, sans lampe. */
import contract from '../../../ladybug-protocol/src/test/resources/protocol/contract-v10.json';
import type { Frame, GameStatus } from '../protocol/messages';

const reference = contract.server.find((message) => message.type === 'frame') as unknown as Frame;

export function sampleFrame(status: GameStatus): Frame {
  return { ...reference, lamps: [], status };
}
