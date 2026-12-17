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
package com.kycox.game.server;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import org.springframework.web.socket.TextMessage;

import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.ServerMessage;
import com.kycox.game.protocol.ServerMessage.Frame;

/**
 * Les navigateurs accueillis, qui reçoivent chaque message du jeu (étape W3).
 *
 * <p>Toutes les méthodes sont appelées par le <b>fil du jeu</b> : une arrivée
 * passe par la {@code GameLoop}, entre deux diffusions. Le nouvel arrivant reçoit
 * ainsi le dernier labyrinthe avant le moindre état de la partie.
 *
 * <p>En mode lampe, chacun reçoit l'image de son personnage (étape W9a).
 *
 * <p>Depuis W10, une image n'est envoyée en entier qu'à l'arrivée, après un nouveau
 * labyrinthe et toutes les {@value #FULL_FRAME_EVERY} images ; entre deux, la connexion ne
 * reçoit que ce qui a changé depuis la dernière image qu'elle a reçue.
 */
public class ClientSessions implements MessageSink {
	/** Une image complète au moins toutes les 50 images, pour qu'une erreur ne dure pas. */
	static final int FULL_FRAME_EVERY = 50;

	private final MessageCodec codec;
	/** Le personnage tenu par un joueur, {@code null} pour un spectateur. */
	private final UnaryOperator<String> characterOf;
	/** Les connexions et le nom du joueur de chacune. */
	private final Map<ClientConnection, String> connections = new LinkedHashMap<>();
	/** La dernière image reçue par chaque connexion : la base des images en différence. */
	private final Map<ClientConnection, Baseline> baselines = new HashMap<>();
	private TextMessage layout;

	public ClientSessions(MessageCodec codec, UnaryOperator<String> characterOf) {
		this.codec = codec;
		this.characterOf = characterOf;
	}

	void join(ClientConnection connection, ServerMessage.Welcome welcome) {
		connection.send(text(welcome));
		if (layout != null) {
			connection.send(layout);
		}
		connections.put(connection, welcome.playerName());
	}

	void leave(ClientConnection connection) {
		connections.remove(connection);
		baselines.remove(connection);
	}

	@Override
	public void send(ServerMessage message) {
		var isLayout = message instanceof ServerMessage.Layout;
		if (connections.isEmpty() && !isLayout) {
			return; // personne à qui envoyer : inutile d'écrire le JSON
		}
		if (message instanceof Frame frame) {
			var texts = new FrameTexts();
			connections.keySet().forEach(connection -> sendFrame(connection, frame, texts));
			return;
		}
		var text = text(message);
		if (isLayout) {
			layout = text;
			baselines.clear(); // la prochaine image est complète
		}
		connections.keySet().forEach(connection -> connection.send(text));
	}

	@Override
	public void sendToEach(Function<String, ServerMessage> messageFor) {
		// chaque point de vue n'est écrit en JSON qu'une fois
		var views = new HashMap<String, ServerMessage>();
		var texts = new FrameTexts();
		connections.forEach((connection, player) -> {
			var view = views.computeIfAbsent(characterOf.apply(player), messageFor);
			if (view instanceof Frame frame) {
				sendFrame(connection, frame, texts);
			} else {
				connection.send(texts.plain(view));
			}
		});
	}

	@Override
	public void sendToCharacter(String character, ServerMessage message) {
		var text = text(message);
		connections.forEach((connection, player) -> {
			if (character.equals(characterOf.apply(player))) {
				connection.send(text);
			}
		});
	}

	private void sendFrame(ClientConnection connection, Frame frame, FrameTexts texts) {
		var baseline = baselines.get(connection);
		if (baseline == null || baseline.sinceFull >= FULL_FRAME_EVERY - 1
		        || baseline.frame.layoutVersion() != frame.layoutVersion()) {
			connection.send(texts.full(frame));
			baselines.put(connection, new Baseline(frame, 0));
		} else {
			connection.send(texts.delta(baseline.frame, frame));
			baselines.put(connection, new Baseline(frame, baseline.sinceFull + 1));
		}
	}

	/** Le message commun n'est écrit en JSON qu'une fois, quel que soit le nombre de navigateurs. */
	private TextMessage text(ServerMessage message) {
		return new TextMessage(codec.encode(message));
	}

	/** La dernière image reçue par une connexion, et combien d'images en différence ont suivi une image complète. */
	private record Baseline(Frame frame, int sinceFull) {
	}

	/**
	 * Les textes d'une diffusion : chacun n'est écrit en JSON qu'une fois, même pour
	 * plusieurs connexions qui ont la même base.
	 */
	private final class FrameTexts {
		private final Map<ServerMessage, TextMessage> plain = new IdentityHashMap<>();
		private final Map<Frame, TextMessage> full = new IdentityHashMap<>();
		private final Map<Frame, Map<Frame, TextMessage>> deltas = new IdentityHashMap<>();

		TextMessage plain(ServerMessage message) {
			return plain.computeIfAbsent(message, ClientSessions.this::text);
		}

		TextMessage full(Frame frame) {
			return full.computeIfAbsent(frame, ClientSessions.this::text);
		}

		TextMessage delta(Frame base, Frame frame) {
			return deltas.computeIfAbsent(base, key -> new IdentityHashMap<>()).computeIfAbsent(frame,
			        key -> text(FrameDiffer.diff(base, key)));
		}
	}
}
