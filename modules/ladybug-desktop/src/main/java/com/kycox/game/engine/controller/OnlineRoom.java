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
package com.kycox.game.engine.controller;

import com.kycox.game.client.OnlineSession;
import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.engine.controller.RoomPicture.Refusal;
import com.kycox.game.input.InputSource;
import com.kycox.game.menu.MenuCommand;
import com.kycox.game.protocol.RejectionReason;
import com.kycox.game.protocol.ServerMessage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * La salle d'une session du serveur, vue de ce poste : elle montre ce que le serveur annonce
 * et lui transmet les demandes. Le serveur décide de tout (qui organise, quels personnages
 * sont libres, combien de Ladybug) : un refus est seulement montré.
 *
 * <p>Sur ce poste, toutes les touches et toutes les manettes pilotent la même personne. Comme sur
 * la page web, on arrive sans choix de personnage de ce poste (spectateur tant que le serveur n'en
 * donne pas), et la confirmation est une demande explicite : « prêt », puis « changer ».
 *
 * <p>Tout se passe dans le fil de l'affichage : {@link #refresh()} lit les messages arrivés.
 */
public class OnlineRoom implements RoomControls {
	/** La case « je regarde seulement » : le serveur la comprend comme « aucun personnage ». */
	private static final String WATCHING = null;

	private final OnlineSession session;
	private boolean left;

	public OnlineRoom(OnlineSession session) {
		this.session = session;
	}

	/**
	 * Lit ce que le serveur a dit.
	 *
	 * @return les messages lus, pour la partie qui suit la même session
	 */
	public List<ServerMessage> refresh() {
		return session.drain();
	}

	private boolean isReady() {
		return mine().map(ServerMessage.Player::ready).orElse(false);
	}

	private Optional<ServerMessage.Player> mine() {
		return lobbyPlayers().stream().filter(player -> player.name().equals(session.playerName().orElse(null)))
		        .findFirst();
	}

	private List<ServerMessage.Player> lobbyPlayers() {
		return session.lobby().map(ServerMessage.LobbyState::players).orElse(List.of());
	}

	/** Vrai quand la liaison avec le serveur est coupée. */
	public boolean isLost() {
		return session.isLost();
	}

	/** Vrai après {@link #quit()}. */
	public boolean hasLeft() {
		return left;
	}

	/** Coupe la liaison, sans rien dire au serveur : elle est déjà rompue. */
	public void disconnect() {
		session.disconnect();
	}

	/** Quitte la session et le serveur. */
	public void quit() {
		left = true;
		session.leave();
		session.disconnect();
	}

	@Override
	public void apply(InputSource device, MenuCommand command) {
		ask(() -> carryOut(command));
	}

	/** Toute demande efface le refus précédent : l'écran ne montre que la réponse à la dernière. */
	private void ask(Runnable request) {
		session.clearRejection();
		request.run();
	}

	private void carryOut(MenuCommand command) {
		switch (command) {
		case LEFT -> changeCharacter(-1);
		case RIGHT -> changeCharacter(1);
		case UP -> session.chooseLadybugCount(ladybugCount() + 1);
		case DOWN -> session.chooseLadybugCount(ladybugCount() - 1);
		case CONFIRM -> session.launch();
		case BACK -> quit();
		}
	}

	/**
	 * Comme sur la page web : un spectateur prend un personnage libre, puis la même touche déclare
	 * « prêt », et de nouveau « changer » pour reprendre la main sur son choix.
	 */
	@Override
	public void join(InputSource device) {
		if (session.character().isEmpty()) {
			ask(() -> freeCharacters().stream().findFirst().ifPresent(session::chooseCharacter));
		} else {
			ask(() -> session.ready(!isReady()));
		}
	}

	/** Un appareil débranché ne retire pas la personne de la salle. */
	@Override
	public void leave(InputSource device) {
		// rien : la salle est celle de la personne, pas de l'appareil
	}

	@Override
	public boolean contains(InputSource device) {
		return true;
	}

	@Override
	public void launchFromKeyboard() {
		ask(session::launch);
	}

	@Override
	public void addKeyboardPlayer() {
		ask(() -> session.expectPlayers(expectedPlayers() + 1));
	}

	@Override
	public void removeLastPlayer() {
		ask(() -> session.expectPlayers(expectedPlayers() - 1));
	}

	/** Le personnage libre suivant ou précédent, sans repasser par « je regarde ». */
	public void selectCharacter(int step) {
		var mine = session.character().orElse(null);
		var choices = selectableCharacters(mine);
		if (choices.isEmpty()) {
			return;
		}
		var current = mine == null ? -Integer.signum(step) : choices.indexOf(mine);
		var wanted = choices.get(Math.floorMod(current + step, choices.size()));
		if (!wanted.equals(mine)) {
			ask(() -> session.chooseCharacter(wanted));
		}
	}

	/** Se déclare prêt, ou ne l'est plus. */
	public void toggleReady() {
		ask(() -> session.ready(!isReady()));
	}

	public void launch() {
		ask(session::launch);
	}

	/** Demande au serveur un Ladybug de plus ou de moins. */
	public void changeLadybugCount(int step) {
		ask(() -> session.chooseLadybugCount(ladybugCount() + step));
	}

	/**
	 * Le personnage suivant ou précédent, parmi le mien et ceux que personne ne tient, dans l'ordre du
	 * serveur. Après le dernier vient « je regarde seulement », comme dans la salle du poste.
	 */
	private void changeCharacter(int step) {
		var mine = session.character().orElse(null);
		var ring = new ArrayList<String>(selectableCharacters(mine));
		ring.add(WATCHING);
		var wanted = ring.get(Math.floorMod(ring.indexOf(mine) + step, ring.size()));
		if (!Objects.equals(wanted, mine)) {
			session.chooseCharacter(wanted);
		}
	}

	private List<String> selectableCharacters(String mine) {
		var held = lobbyPlayers().stream().map(ServerMessage.Player::character).filter(Objects::nonNull).toList();
		return proposedCharacters().stream().filter(name -> name.equals(mine) || !held.contains(name)).toList();
	}

	/** Les personnages que personne d'autre ne tient. */
	private List<String> freeCharacters() {
		return selectableCharacters(null);
	}

	private List<String> proposedCharacters() {
		return session.lobby().map(ServerMessage.LobbyState::characters).orElse(List.of());
	}

	private int ladybugCount() {
		return session.lobby().map(state -> state.ladybugs().size()).orElse(1);
	}

	private int expectedPlayers() {
		return session.lobby().map(state -> Math.max(state.expectedPlayers(), state.players().size())).orElse(1);
	}

	/** @return ce que l'écran montre ; vide tant que le serveur n'a pas décrit la salle */
	public Optional<RoomPicture> picture() {
		return session.lobby().map(this::pictureOf);
	}

	/** Seul l'organisateur change les réglages, et plus une fois le décompte lancé, comme sur la page web. */
	public boolean canChangeSettings() {
		return picture().filter(picture -> picture.countdown() == 0).flatMap(RoomPicture::mySeat)
		        .map(RoomPicture.Seat::organizer).orElse(false);
	}

	private RoomPicture pictureOf(ServerMessage.LobbyState state) {
		var seats = seatsOf(state);
		return new RoomPicture(session.code().orElse(""), session.invitation().orElse(""), seats, state.ladybugs().size(), state.expectedPlayers(),
		        state.countdown(), isOrganizer(seats) && state.canStart(), colorsOf(state), refusal());
	}

	private List<RoomPicture.Seat> seatsOf(ServerMessage.LobbyState state) {
		var me = session.playerName().orElse(null);
		return state.players().stream().map(player -> new RoomPicture.Seat(player.name(), player.character(),
		        player.ready(), player.organizer(), player.name().equals(me))).toList();
	}

	private static boolean isOrganizer(List<RoomPicture.Seat> seats) {
		return seats.stream().anyMatch(seat -> seat.mine() && seat.organizer());
	}

	private static Map<String, LadybugColor> colorsOf(ServerMessage.LobbyState state) {
		var colors = new HashMap<String, LadybugColor>();
		state.ladybugs().forEach(seat -> colors.put(seat.name(), seat.color()));
		return colors;
	}

	private Optional<Refusal> refusal() {
		return session.rejection().map(OnlineRoom::refusalOf);
	}

	private static Refusal refusalOf(RejectionReason reason) {
		return switch (reason) {
		case CHARACTER_UNAVAILABLE -> Refusal.CHARACTER_TAKEN;
		case PLAYER_COUNT_REFUSED -> Refusal.PLAYER_COUNT;
		case LADYBUG_COUNT_REFUSED -> Refusal.LADYBUG_COUNT;
		case START_IMPOSSIBLE -> Refusal.CANNOT_START;
		default -> Refusal.OTHER;
		};
	}
}
