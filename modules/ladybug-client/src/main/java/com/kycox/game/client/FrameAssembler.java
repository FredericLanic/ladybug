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
package com.kycox.game.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.ProtocolException;
import com.kycox.game.protocol.ServerMessage;

import java.util.Optional;

/**
 * Lit les messages du serveur et recolle les images en différence sur la dernière image,
 * comme la page web. Le recollage se fait sur le JSON : une différence ne porte que les
 * champs changés, et {@link MessageCodec} refuse, à raison, un message incomplet.
 */
class FrameAssembler {

	private static final String TYPE = "type";

	private final MessageCodec codec = new MessageCodec();
	private final ObjectMapper json = new ObjectMapper();
	private ObjectNode lastFrame;

	/**
	 * @return le message, une image en différence devenant une image complète ; vide pour une
	 *         différence reçue sans image de départ
	 * @throws ProtocolException si le message est illisible
	 */
	Optional<ServerMessage> assemble(String text) {
		var tree = parse(text);
		return switch (tree.path(TYPE).asText()) {
		case "frameDelta" -> applyDelta(tree);
		case "frame" -> Optional.of(keep((ObjectNode) tree, text));
		case "layout" -> {
			forget(); // le serveur renvoie alors une image complète
			yield Optional.of(codec.decodeFromServer(text));
		}
		default -> Optional.of(codec.decodeFromServer(text));
		};
	}

	/** La prochaine différence n'a plus d'image de départ. */
	void forget() {
		lastFrame = null;
	}

	private Optional<ServerMessage> applyDelta(JsonNode delta) {
		if (lastFrame == null) {
			return Optional.empty();
		}
		var merged = lastFrame.deepCopy();
		// absents d'une différence, les sons et les messages de score veulent dire « aucun »
		merged.putArray("sounds");
		merged.putArray("scoreMessages");
		delta.fields().forEachRemaining(field -> merged.set(field.getKey(), field.getValue()));
		merged.put(TYPE, "frame");
		return Optional.of(keep(merged, merged.toString()));
	}

	private ServerMessage keep(ObjectNode frame, String text) {
		var message = codec.decodeFromServer(text);
		lastFrame = frame;
		return message;
	}

	private JsonNode parse(String text) {
		try {
			return json.readTree(text);
		} catch (JsonProcessingException e) {
			throw new ProtocolException("Message illisible", e);
		}
	}
}
