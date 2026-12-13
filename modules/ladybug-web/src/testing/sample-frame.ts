/** Pour les tests : une image de partie, tirée du fichier de référence du protocole, sans lampe. */
import contract from '../../../ladybug-protocol/src/test/resources/protocol/contract-v3.json';
import type { Frame, GameStatus } from '../protocol/messages';

const reference = contract.server.find((message) => message.type === 'frame') as unknown as Frame;

export function sampleFrame(status: GameStatus): Frame {
  return { ...reference, lamps: [], status };
}
