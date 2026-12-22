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

import com.kycox.game.protocol.ClientMessage;
import com.kycox.game.protocol.GameSettings;
import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.MoveDirection;
import com.kycox.game.protocol.Protocol;
import com.kycox.game.protocol.ProtocolException;
import com.kycox.game.protocol.RejectionReason;
import com.kycox.game.protocol.ServerMessage;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * La conversation avec le serveur, vue du client : ses demandes et ce qu'il sait de sa
 * session. Les messages reçus sont mis à la file par les fils du réseau et lus par
 * {@link #drain()} : tout le reste se fait dans le seul fil qui appelle cette méthode.
 */
public class OnlineSession implements GameTransport.Listener {

	/** Où se trouve le client : la partie commune, qu'il ignore, ou une session à code. */
	public enum Place {
		CONNECTING, SHARED, SESSION
	}

	private final MessageCodec codec = new MessageCodec();
	/** Le serveur où la session est ouverte ; {@code null} quand on ne sait pas où, donc sans lien d'invitation. */
	private final ServerAddress server;
	private final FrameAssembler assembler = new FrameAssembler();
	private final Queue<String> inbox = new ConcurrentLinkedQueue<>();
	private final AtomicBoolean cut = new AtomicBoolean();
	private boolean lost;
	private GameTransport transport;
	private Place place = Place.CONNECTING;
	private boolean joiningSession;
	private String requestedCode;
	private String code;
	private String playerName;
	private ServerMessage.LobbyState lobby;
	private RejectionReason rejection;

	/** Une session dont on ne connaît pas le serveur : elle n'a pas de lien d'invitation. */
	public OnlineSession() {
		this(null);
	}

	/** @param server le serveur où la session s'ouvre ; son adresse donne le lien d'invitation */
	public OnlineSession(ServerAddress server) {
		this.server = server;
	}

	/** Branche la liaison ouverte et salue le serveur. */
	public void start(GameTransport opened) {
		transport = opened;
		send(new ClientMessage.Hello(Protocol.VERSION));
	}

	@Override
	public void received(String text) {
		inbox.add(text);
	}

	@Override
	public void lost() {
		cut.set(true);
	}

	/**
	 * Lit les messages arrivés.
	 *
	 * @return ceux qui concernent la session, dans l'ordre, les images complétées
	 */
	public List<ServerMessage> drain() {
		var concerned = new ArrayList<ServerMessage>();
		// lu avant la file : ce qui a précédé la coupure, un refus par exemple, y est déjà
		var cutBeforeReading = cut.get();
		try {
			for (var text = inbox.poll(); text != null; text = inbox.poll()) {
				assembler.assemble(text).filter(this::apply).ifPresent(concerned::add);
			}
		} catch (ProtocolException e) {
			giveUp();
		}
		lost |= cutBeforeReading;
		return concerned;
	}

	/** @return vrai si le message concerne la session */
	private boolean apply(ServerMessage message) {
		if (message instanceof ServerMessage.Welcome welcome) {
			enter(welcome);
		} else if (message instanceof ServerMessage.Rejected rejected) {
			refused(rejected.reason());
		} else if (message instanceof ServerMessage.SessionCreated created) {
			code = created.code();
		} else if (place != Place.SESSION) {
			return false; // la partie commune se regarde sur le web, pas ici
		} else if (message instanceof ServerMessage.LobbyState state) {
			lobby = state;
		}
		return true;
	}

	private void enter(ServerMessage.Welcome welcome) {
		playerName = welcome.playerName();
		place = joiningSession ? Place.SESSION : Place.SHARED;
		code = joiningSession ? requestedCode : null;
		joiningSession = false;
		lobby = null;
		assembler.forget(); // une différence de la partie quittée ne complète rien
	}

	private void refused(RejectionReason reason) {
		rejection = reason;
		// les autres refus peuvent arriver avant l'accueil dans la nouvelle session
		if (reason == RejectionReason.SERVER_FULL || reason == RejectionReason.UNKNOWN_SESSION) {
			joiningSession = false;
		}
	}

	private void giveUp() {
		lost = true;
		inbox.clear();
		transport.close();
	}

	/** Sans effet tant qu'une demande de session attend sa réponse, comme {@link #joinSession}. */
	public void createSession(int expectedPlayers, GameSettings settings) {
		enterSession(new ClientMessage.CreateSession(expectedPlayers, settings), null);
	}

	public void joinSession(String typed) {
		// écrit comme le serveur le lit, pour l'afficher ensuite
		var wanted = typed.strip().toUpperCase(Locale.ROOT);
		enterSession(new ClientMessage.JoinSession(wanted), wanted);
	}

	private void enterSession(ClientMessage request, String wantedCode) {
		if (joiningSession) {
			return; // un second accueil nous ferait croire revenus dans la partie commune
		}
		joiningSession = true;
		requestedCode = wantedCode;
		rejection = null;
		send(request);
	}

	public void leave() {
		joiningSession = false;
		send(new ClientMessage.Leave());
	}

	public void chooseCharacter(String character) {
		send(new ClientMessage.ChooseCharacter(character));
	}

	public void ready(boolean ready) {
		send(new ClientMessage.Ready(ready));
	}

	public void expectPlayers(int count) {
		send(new ClientMessage.ExpectPlayers(count));
	}

	public void chooseLadybugCount(int count) {
		send(new ClientMessage.SetLadybugCount(count));
	}

	/** Change la lampe et le niveau de départ de la salle ; le serveur n'écoute que l'organisateur. */
	public void changeSettings(GameSettings settings) {
		send(new ClientMessage.ChangeSettings(settings));
	}

	public void launch() {
		send(new ClientMessage.Start());
	}

	public void move(MoveDirection direction) {
		send(new ClientMessage.Move(direction));
	}

	/** Quitte le serveur. */
	public void disconnect() {
		transport.close();
	}

	private void send(ClientMessage message) {
		transport.send(codec.encode(message));
	}

	public Place place() {
		return place;
	}

	/** Vrai une fois lus, par {@link #drain()}, les messages reçus avant la coupure. */
	public boolean isLost() {
		return lost;
	}

	/** Le nom donné par le serveur, celui sous lequel on apparaît dans la salle. */
	public Optional<String> playerName() {
		return Optional.ofNullable(playerName);
	}

	public Optional<String> code() {
		return Optional.ofNullable(code);
	}

	/** @return le lien à donner aux invités ; vide tant qu'on n'a pas de session ou qu'on ignore le serveur */
	public Optional<String> invitation() {
		return Optional.ofNullable(server).flatMap(address -> code().map(address::invitationFor));
	}

	public Optional<ServerMessage.LobbyState> lobby() {
		return Optional.ofNullable(lobby);
	}

	/** Le personnage que la salle donne à ce poste ; vide pour un spectateur. */
	public Optional<String> character() {
		return lobby().stream().flatMap(state -> state.players().stream())
		        .filter(player -> player.name().equals(playerName) && player.character() != null)
		        .map(ServerMessage.Player::character).findFirst();
	}

	/** Oublie le dernier refus : l'écran ne doit plus le montrer. */
	public void clearRejection() {
		rejection = null;
	}

	/** Le dernier refus reçu depuis la dernière demande de session. */
	public Optional<RejectionReason> rejection() {
		return Optional.ofNullable(rejection);
	}
}
