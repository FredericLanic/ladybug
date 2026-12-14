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

import static com.kycox.game.tools.GameMainConstants.PACE;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.springframework.context.event.EventListener;

import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.model.ConnectedPlayers;
import com.kycox.game.engine.model.GameLoop;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.protocol.ServerMessage;

/**
 * La salle d'attente (étapes W6a et W6b), une par partie du serveur : qui
 * est là, avec quel personnage, et quand la partie part.
 *
 * <p>Les règles :
 * <ul>
 * <li>le premier arrivé est l'<b>organisateur</b> ; s'il part, le suivant le
 * remplace ;</li>
 * <li>chacun reçoit le premier personnage libre, Ladybug d'abord, tant que le
 * nombre attendu n'est pas atteint ; les autres regardent ;</li>
 * <li>chaque joueur confirme son personnage avec « Prêt » ; en changer annule
 * la confirmation ;</li>
 * <li>rien ne part tout seul : quand quelqu'un tient Ladybug et que tous les
 * joueurs sont prêts, l'organisateur lance, et la partie part après
 * {@value #COUNTDOWN_SECONDS} secondes ;</li>
 * <li>un changement parmi les joueurs pendant le décompte l'annule ;</li>
 * <li>après une partie, chacun confirme de nouveau.</li>
 * </ul>
 *
 * <p>Comme le {@link NetworkController}, ses demandes arrivent sur les fils du
 * réseau et sont exécutées sur le fil du jeu par la {@link GameLoop}.
 */
public class WaitingRoom {
	static final int COUNTDOWN_SECONDS = 3;
	private static final int BEATS_PER_SECOND = 1000 / PACE;

	private final GameLoop gameLoop;
	private final ConnectedPlayers players;
	private final GameModel gameModel;
	private final Supplier<List<String>> ghostNames;
	private final int maxPlayers;
	private final Consumer<ServerMessage> publisher;

	private final Set<String> members = new LinkedHashSet<>();
	/** Ceux qui ont demandé à regarder : on ne leur redonne pas de personnage. */
	private final Set<String> watchers = new LinkedHashSet<>();
	/** Les joueurs qui ont confirmé leur personnage. */
	private final Set<String> readyMembers = new LinkedHashSet<>();
	private int expectedPlayers;
	private int countdownBeats;
	private boolean gameRunning;

	/**
	 * @param ghostNames les fantômes de la partie
	 * @param maxPlayers Ladybug et les fantômes jouables par des humains
	 * @param publisher  envoie l'état de la salle à tous les navigateurs
	 */
	public WaitingRoom(GameLoop gameLoop, ConnectedPlayers players, GameModel gameModel,
	        Supplier<List<String>> ghostNames, int maxPlayers, Consumer<ServerMessage> publisher) {
		this.gameLoop = gameLoop;
		this.players = players;
		this.gameModel = gameModel;
		this.ghostNames = ghostNames;
		this.maxPlayers = maxPlayers;
		this.publisher = publisher;
	}

	/** Le compte entre dans la salle ; hors partie, il reçoit un personnage libre. */
	public void join(String account) {
		gameLoop.submit(() -> {
			members.add(account);
			if (!gameRunning) {
				fillSeats();
			}
			changed();
		});
	}

	/**
	 * Le compte s'est déconnecté : son personnage est libéré. Rien ne change pour
	 * un compte qui n'est pas entré (celui qui regarde la partie commune).
	 */
	public void leave(String account) {
		gameLoop.submit(() -> {
			if (!members.remove(account)) {
				return;
			}
			watchers.remove(account);
			readyMembers.remove(account);
			players.leave(account);
			if (members.isEmpty()) {
				expectedPlayers = 0;
			} else if (!gameRunning) {
				fillSeats();
			}
			changed();
		});
	}

	/**
	 * Le compte prend un personnage ({@code null} : il regarde).
	 *
	 * @param onRefused appelé, sur le fil du jeu, si le compte n'est pas dans la
	 *                  salle, pendant une partie, si la salle est complète ou si le
	 *                  personnage n'est pas libre
	 */
	public void choose(String account, String character, Runnable onRefused) {
		gameLoop.submit(() -> {
			var previous = players.characterOf(account);
			var newSeat = character != null && previous.isEmpty();
			if (!members.contains(account) || gameRunning || newSeat && !hasFreeSeat()
			        || !players.choose(account, character)) {
				onRefused.run();
				return;
			}
			if (character == null) {
				watchers.add(account);
				// la place rendue revient à quelqu'un qui attend
				fillSeats();
			} else {
				watchers.remove(account);
			}
			if (!Objects.equals(previous.orElse(null), character)) {
				readyMembers.remove(account);
				changed();
			}
		});
	}

	/**
	 * Le joueur confirme son personnage, ou retire sa confirmation.
	 *
	 * @param onRefused appelé, sur le fil du jeu, pendant une partie ou si le
	 *                  compte n'a pas de personnage
	 */
	public void ready(String account, boolean ready, Runnable onRefused) {
		gameLoop.submit(() -> {
			if (gameRunning || players.characterOf(account).isEmpty()) {
				onRefused.run();
				return;
			}
			if (ready ? readyMembers.add(account) : readyMembers.remove(account)) {
				changed();
			}
		});
	}

	/**
	 * Le nombre de joueurs attendus.
	 *
	 * @param onRefused appelé si le compte n'est pas l'organisateur, pendant une
	 *                  partie, ou si le nombre est impossible
	 */
	public void expect(String account, int count, Runnable onRefused) {
		gameLoop.submit(() -> {
			if (gameRunning || !isOrganizer(account) || count < 1 || count > maxPlayers) {
				onRefused.run();
				return;
			}
			expectedPlayers = count;
			freeExtraSeats();
			fillSeats();
			changed();
		});
	}

	/**
	 * Les réglages de la partie.
	 *
	 * @param solo      vrai pour une partie solo, qui règle sa lampe elle-même
	 * @param onRefused appelé si le compte n'est pas l'organisateur, pendant une
	 *                  partie, ou si le niveau n'existe pas
	 */
	public void settings(String account, boolean litLamp, int startLevel, boolean solo, Runnable onRefused) {
		gameLoop.submit(() -> {
			if (gameRunning || !isOrganizer(account) || !gameModel.chooseSettings(litLamp, startLevel, solo)) {
				onRefused.run();
			}
		});
	}

	/**
	 * Lancer le décompte : accepté de l'organisateur, depuis l'écran de
	 * présentation, si quelqu'un tient Ladybug et que tous les joueurs sont prêts.
	 *
	 * @param onRefused appelé, sur le fil du jeu, sinon
	 */
	public void start(String account, Runnable onRefused) {
		gameLoop.submit(() -> {
			if (!isOrganizer(account) || countdownBeats > 0 || !canStart() || !gameModel.isProgramPresentation()) {
				onRefused.run();
				return;
			}
			countdownBeats = COUNTDOWN_SECONDS * BEATS_PER_SECOND;
			publish();
		});
	}

	/** À chaque battement : le décompte, et le retour dans la salle après la partie. */
	@EventListener(EventGameModel.class)
	public void onBeat() {
		if (gameRunning) {
			if (gameModel.isProgramPresentation()) {
				gameRunning = false;
				readyMembers.clear();
				players.releaseGhosts();
				fillSeats();
				publish();
			}
		} else if (countdownBeats > 0 && gameModel.isProgramPresentation()) {
			countdownBeats--;
			if (countdownBeats == 0) {
				gameLoop.submit(this::launchIfStillReady);
			} else if (countdownBeats % BEATS_PER_SECOND == 0) {
				publish();
			}
		}
	}

	/** Un départ a pu être traité entre la fin du décompte et cet ordre. */
	private void launchIfStillReady() {
		if (canStart() && gameModel.isProgramPresentation()) {
			launch();
		}
	}

	private void launch() {
		countdownBeats = 0;
		gameRunning = true;
		publish();
		gameModel.startWithHumanGhosts(players.humanGhosts());
	}

	/**
	 * La salle a changé : le décompte est annulé si tous ne sont plus prêts, puis
	 * tous sont prévenus.
	 */
	private void changed() {
		if (!canStart()) {
			countdownBeats = 0;
		}
		publish();
	}

	/**
	 * Les premiers arrivés ont reçu un personnage avant que le nombre soit choisi :
	 * les derniers arrivés en trop le rendent. Ladybug reste prise.
	 */
	private void freeExtraSeats() {
		var extras = new ArrayList<>(members.stream().filter(member -> players.characterOf(member)
		        .filter(character -> !PlayerInputs.LADYBUG.equals(character)).isPresent()).toList());
		while (seated() > expectedPlayers && !extras.isEmpty()) {
			var extra = extras.remove(extras.size() - 1);
			readyMembers.remove(extra);
			players.leave(extra);
		}
	}

	/** Donne les personnages libres à ceux qui attendent, dans l'ordre d'arrivée. */
	private void fillSeats() {
		var characters = characters();
		members.stream().filter(member -> !watchers.contains(member))
		        .filter(member -> players.characterOf(member).isEmpty()).forEach(member -> {
			        if (hasFreeSeat()) {
				        seat(member, characters);
			        }
		        });
	}

	/** Le compte prend le premier personnage qu'on lui accorde ; sinon, il regarde. */
	private void seat(String member, List<String> characters) {
		for (var character : characters) {
			if (players.choose(member, character)) {
				return;
			}
		}
	}

	private List<String> characters() {
		var characters = new ArrayList<String>();
		characters.add(PlayerInputs.LADYBUG);
		characters.addAll(ghostNames.get());
		return characters;
	}

	private long seated() {
		return members.stream().map(players::characterOf).filter(Optional::isPresent).count();
	}

	private boolean hasFreeSeat() {
		return expectedPlayers == 0 || seated() < expectedPlayers;
	}

	/** Quelqu'un tient Ladybug et chaque joueur a confirmé son personnage. */
	private boolean canStart() {
		return !gameRunning
		        && members.stream().map(players::characterOf)
		                .anyMatch(character -> character.filter(PlayerInputs.LADYBUG::equals).isPresent())
		        && members.stream().filter(member -> players.characterOf(member).isPresent())
		                .allMatch(readyMembers::contains);
	}

	private boolean isOrganizer(String account) {
		return members.stream().findFirst().filter(account::equals).isPresent();
	}

	private void publish() {
		var list = members.stream().map(member -> new ServerMessage.Player(member,
		        players.characterOf(member).orElse(null), readyMembers.contains(member), isOrganizer(member))).toList();
		var countdown = (countdownBeats + BEATS_PER_SECOND - 1) / BEATS_PER_SECOND;
		publisher.accept(new ServerMessage.LobbyState(list, characters(), canStart(), expectedPlayers, maxPlayers,
		        countdown));
	}
}
