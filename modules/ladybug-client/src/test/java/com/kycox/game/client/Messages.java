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

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.ServerMessage;
import com.kycox.game.constant.sounds.Sounds;

import java.util.List;

/** Les messages du serveur dont les tests du client ont besoin, déjà écrits en JSON. */
final class Messages {

	private static final MessageCodec CODEC = new MessageCodec();

	private Messages() {
	}

	static String json(ServerMessage message) {
		return CODEC.encode(message);
	}

	static ServerMessage.Frame frame(int score, List<Sounds> sounds) {
		return new ServerMessage.Frame(2, GameStatus.IN_GAME, 1, score, 1, List.of(), List.of(), List.of(), List.of(),
		        false, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), sounds);
	}

	/** Une différence qui ne change que le score. */
	static ServerMessage.FrameDelta delta(Integer score, List<Sounds> sounds) {
		return new ServerMessage.FrameDelta(2, null, null, score, null, null, null, null, null, null, null, null,
		        null, null, null, null, sounds, null);
	}

	static ServerMessage.Layout layout() {
		return new ServerMessage.Layout(2, 0, 0, null, List.of(), List.of());
	}
}
