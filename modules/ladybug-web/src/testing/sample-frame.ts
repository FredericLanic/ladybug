/** Pour les tests : une image de partie, tirée du fichier de référence du protocole. */
import contract from '../../../ladybug-protocol/src/test/resources/protocol/contract-v1.json';
import type { Frame, GameStatus } from '../protocol/messages';

const reference = contract.server.find((message) => message.type === 'frame') as unknown as Frame;

export function sampleFrame(status: GameStatus): Frame {
  return { ...reference, status };
}
