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
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.springframework.context.event.EventListener;

import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.model.ConnectedPlayers;
import com.kycox.game.engine.model.GameLoop;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.protocol.NoticeCode;
import com.kycox.game.protocol.ServerMessage;
import com.kycox.game.tools.timer.TickCountdown;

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
 * joueurs sont prêts, l'organisateur lance ;</li>
 * <li>le niveau se charge aussitôt ; le décompte s'affiche dessus pendant la
 * musique de début et finit quand les personnages peuvent bouger. Il ne
 * s'annule pas ;</li>
 * <li>après une partie, chacun confirme de nouveau.</li>
 * </ul>
 *
 * <p>Comme le {@link NetworkController}, ses demandes arrivent sur les fils du
 * réseau et sont exécutées sur le fil du jeu par la {@link GameLoop}.
 */
public class WaitingRoom {
	private static final int BEATS_PER_SECOND = 1000 / PACE;

	private final GameLoop gameLoop;
	private final ConnectedPlayers players;
	private final GameModel gameModel;
	private final LadybugsGroup ladybugs;
	private final Supplier<List<String>> ghostNames;
	private final int maxPlayers;
	private final Consumer<ServerMessage> publisher;
	/** Envoie un message au seul joueur qui tient ce personnage. */
	private final BiConsumer<String, ServerMessage> toCharacter;
	/** Les battements entre le lancement et le premier mouvement. */
	private final int startingBeats;

	private final Set<String> members = new LinkedHashSet<>();
	/** Ceux qui ont demandé à regarder : on ne leur redonne pas de personnage. */
	private final Set<String> watchers = new LinkedHashSet<>();
	/** Les joueurs qui ont confirmé leur personnage. */
	private final Set<String> readyMembers = new LinkedHashSet<>();
	/** Les Ladybug que l'ordinateur pilote, désignés par leur nom : le choix de l'organisateur, gardé d'une partie à l'autre. */
	private final Set<String> computerSeats = new LinkedHashSet<>();
	/** Les fantômes repris par l'ordinateur dont le joueur a déjà été prévenu. */
	private final Set<String> takenOverGhosts = new LinkedHashSet<>();
	private int expectedPlayers;
	private int countdownBeats;
	private boolean gameRunning;

	/**
	 * @param ladybugs   les Ladybug connus ; ceux qui sont en jeu sont des personnages à choisir
	 * @param ghostNames les fantômes de la partie
	 * @param maxPlayers un Ladybug et les fantômes jouables par des humains : chaque
	 *                   Ladybug de plus en jeu ajoute une place
	 * @param publisher  envoie l'état de la salle à tous les navigateurs
	 * @param toCharacter envoie un message au joueur qui tient ce personnage, et à lui seul
	 * @param startingMilliseconds la durée du début de niveau, musique comprise
	 */
	public WaitingRoom(GameLoop gameLoop, ConnectedPlayers players, GameModel gameModel, LadybugsGroup ladybugs,
	        Supplier<List<String>> ghostNames, int maxPlayers, Consumer<ServerMessage> publisher,
	        BiConsumer<String, ServerMessage> toCharacter, long startingMilliseconds) {
		this.gameLoop = gameLoop;
		this.players = players;
		this.gameModel = gameModel;
		this.ladybugs = ladybugs;
		this.ghostNames = ghostNames;
		this.maxPlayers = maxPlayers;
		this.publisher = publisher;
		this.toCharacter = toCharacter;
		// un battement de plus : celui qui charge le niveau, avant que la durée ne coure
		this.startingBeats = TickCountdown.ticksFor(startingMilliseconds) + 1;
	}

	/** Le compte entre dans la salle ; hors partie, il reçoit un personnage libre. */
	public void join(String account) {
		gameLoop.submit(() -> {
			members.add(account);
			if (!gameRunning) {
				fillSeats();
			}
			publish();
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
			if (gameRunning) {
				// le joueur d'un Ladybug part en pleine partie : l'ordinateur prend le relais
				players.characterOf(account).flatMap(this::ladybugNamed).ifPresent(ladybug -> ladybug.setComputed(true));
			}
			players.leave(account);
			if (gameRunning && seated() == 0) {
				// plus aucun joueur humain : la partie s'arrête
				gameModel.forceStopGame();
			}
			if (members.isEmpty()) {
				expectedPlayers = 0;
			} else if (!gameRunning) {
				fillSeats();
			}
			publish();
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
				publish();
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
				publish();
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
			if (gameRunning || !isOrganizer(account) || count < 1 || count > maxPlayers()) {
				onRefused.run();
				return;
			}
			expectedPlayers = count;
			freeExtraSeats();
			fillSeats();
			publish();
		});
	}

	/**
	 * Le nombre de Ladybug de la partie, de 1 à 4. Ceux qui tenaient un Ladybug
	 * devenu inutile le rendent ; en solo, il reste bleu.
	 *
	 * @param onRefused appelé si le compte n'est pas l'organisateur, pendant une
	 *                  partie, ou si le nombre est impossible
	 */
	public void setLadybugCount(String account, int count, Runnable onRefused) {
		gameLoop.submit(() -> {
			if (gameRunning || !isOrganizer(account) || !gameModel.chooseLadybugCount(count)) {
				onRefused.run();
				return;
			}
			members.stream().filter(member -> players.characterOf(member).filter(this::isOutOfPlay).isPresent())
			        .forEach(member -> {
				        readyMembers.remove(member);
				        players.leave(member);
			        });
			computerSeats.removeIf(name -> !ladybugNames().contains(name));
			if (expectedPlayers > maxPlayers()) {
				expectedPlayers = maxPlayers();
			}
			freeExtraSeats();
			fillSeats();
			publish();
		});
	}

	/**
	 * Qui pilote un Ladybug : l'ordinateur, ou de nouveau un joueur. Le joueur qui
	 * tenait un Ladybug confié à l'ordinateur le rend.
	 *
	 * @param onRefused appelé si le compte n'est pas l'organisateur, pendant une
	 *                  partie, ou si ce n'est pas un Ladybug en jeu
	 */
	public void setLadybugPilot(String account, String character, boolean computer, Runnable onRefused) {
		gameLoop.submit(() -> {
			var ladybug = ladybugNamed(character);
			if (gameRunning || !isOrganizer(account) || ladybug.isEmpty()) {
				onRefused.run();
				return;
			}
			if (computer) {
				computerSeats.add(character);
				members.stream().filter(member -> players.characterOf(member).filter(character::equals).isPresent())
				        .forEach(member -> {
					        readyMembers.remove(member);
					        players.leave(member);
				        });
			} else {
				computerSeats.remove(character);
			}
			ladybug.get().setComputed(computer);
			fillSeats();
			publish();
		});
	}
	/**
	 * La couleur d'un Ladybug, désigné par son nom.
	 *
	 * @param onRefused appelé si le compte n'est pas l'organisateur, pendant une
	 *                  partie, si ce n'est pas un Ladybug en jeu, ou en solo
	 */
	public void chooseColor(String account, String character, LadybugColor color, Runnable onRefused) {
		gameLoop.submit(() -> {
			var seat = ladybugNames().indexOf(character);
			if (gameRunning || !isOrganizer(account) || seat < 0 || !gameModel.chooseLadybugColor(seat, color)) {
				onRefused.run();
				return;
			}
			publish();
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
	 * Lancer la partie : accepté de l'organisateur, depuis l'écran de
	 * présentation, si quelqu'un tient Ladybug et que tous les joueurs sont prêts.
	 *
	 * @param onRefused appelé, sur le fil du jeu, sinon
	 */
	public void start(String account, Runnable onRefused) {
		gameLoop.submit(() -> {
			if (!isOrganizer(account) || !canStart() || !gameModel.isProgramPresentation()) {
				onRefused.run();
				return;
			}
			launch();
		});
	}

	/** À chaque battement : le décompte, et le retour dans la salle après la partie. */
	@EventListener(EventGameModel.class)
	public void onBeat() {
		if (!gameRunning) {
			return;
		}
		if (gameModel.isProgramPresentation()) {
			gameRunning = false;
			countdownBeats = 0;
			takenOverGhosts.clear();
			readyMembers.clear();
			players.releaseGhosts();
			restoreLadybugPilots();
			fillSeats();
			publish();
		} else if (countdownBeats > 0) {
			countdownBeats--;
			if (countdownBeats % BEATS_PER_SECOND == 0) {
				publish();
			}
		} else {
			tellGhostsTakenOverOrReturned();
		}
	}

	/**
	 * Pendant la partie, le joueur dont le fantôme n'a plus de vie, ou en a regagné
	 * une, en est prévenu une seule fois, et lui seul.
	 */
	private void tellGhostsTakenOverOrReturned() {
		members.stream().map(players::characterOf).flatMap(Optional::stream).filter(c -> !players.isLadybug(c))
		        .forEach(character -> {
			        var takenOver = players.isGhostTakenOver(character);
			        if (takenOver && takenOverGhosts.add(character)) {
				        toCharacter.accept(character, new ServerMessage.Notice(NoticeCode.GHOST_TAKEN_OVER));
			        } else if (!takenOver && takenOverGhosts.remove(character)) {
				        toCharacter.accept(character, new ServerMessage.Notice(NoticeCode.GHOST_RETURNED));
			        }
		        });
	}

	private void launch() {
		restoreLadybugPilots();
		countdownBeats = startingBeats;
		gameRunning = true;
		publish();
		gameModel.startWithHumanGhosts(players.humanGhosts());
	}

	/**
	 * Les premiers arrivés ont reçu un personnage avant que le nombre soit choisi :
	 * les derniers arrivés en trop le rendent. Ladybug reste prise.
	 */
	private void freeExtraSeats() {
		var extras = new ArrayList<>(members.stream()
		        .filter(member -> players.characterOf(member).filter(character -> !players.isLadybug(character)).isPresent())
		        .toList());
		while (seated() > expectedPlayers && !extras.isEmpty()) {
			var extra = extras.remove(extras.size() - 1);
			readyMembers.remove(extra);
			players.leave(extra);
		}
	}

	/** Après la partie, seuls les Ladybug confiés à l'ordinateur par l'organisateur restent pilotés par lui. */
	private void restoreLadybugPilots() {
		ladybugs.getLadybugs().forEach(ladybug -> ladybug.setComputed(computerSeats.contains(ladybug.getName())));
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
		var characters = new ArrayList<String>(ladybugNames());
		characters.addAll(ghostNames.get());
		return characters;
	}

	/** Le Ladybug en jeu de ce nom, s'il y en a un. */
	private Optional<Ladybug> ladybugNamed(String name) {
		return ladybugs.getLadybugs().stream().filter(ladybug -> ladybug.getName().equals(name)).findFirst();
	}

	/** Les noms des Ladybug en jeu, dans l'ordre : le premier est {@link PlayerInputs#LADYBUG}. */
	private List<String> ladybugNames() {
		return ladybugs.getLadybugs().stream().map(ladybug -> ladybug.getName()).toList();
	}

	/** Un Ladybug que la partie n'utilise plus : le joueur qui le tenait le rend. */
	private boolean isOutOfPlay(String character) {
		return !ladybugNames().contains(character) && ladybugs.names().contains(character);
	}

	/** Un Ladybug de plus en jeu, c'est une place de plus. */
	private int maxPlayers() {
		return maxPlayers - 1 + ladybugs.getLadybugs().size();
	}

	private long seated() {
		return members.stream().map(players::characterOf).filter(Optional::isPresent).count();
	}

	private boolean hasFreeSeat() {
		return expectedPlayers == 0 || seated() < expectedPlayers;
	}

	/**
	 * Chaque Ladybug en jeu est tenu par un joueur (aucun n'est laissé sans pilote)
	 * et chaque joueur a confirmé son personnage.
	 */
	private boolean canStart() {
		return !gameRunning && seated() > 0
		        && members.stream().map(players::characterOf).flatMap(Optional::stream)
		                .filter(players::isLadybug).count() == humanLadybugCount()
		        && members.stream().filter(member -> players.characterOf(member).isPresent())
		                .allMatch(readyMembers::contains);
	}

	/** Les Ladybug en jeu que l'ordinateur ne pilote pas : un joueur doit tenir chacun. */
	private long humanLadybugCount() {
		return ladybugs.getLadybugs().stream().filter(ladybug -> !computerSeats.contains(ladybug.getName())).count();
	}

	private boolean isOrganizer(String account) {
		return members.stream().findFirst().filter(account::equals).isPresent();
	}

	private void publish() {
		var list = members.stream().map(member -> new ServerMessage.Player(member,
		        players.characterOf(member).orElse(null), readyMembers.contains(member), isOrganizer(member))).toList();
		var countdown = (countdownBeats + BEATS_PER_SECOND - 1) / BEATS_PER_SECOND;
		publisher.accept(new ServerMessage.LobbyState(list, characters(), canStart(), expectedPlayers, maxPlayers(),
		        countdown, ladybugs.getLadybugs().stream()
		                .map(ladybug -> new ServerMessage.LadybugSeat(ladybug.getName(), ladybug.getColor(),
		                        computerSeats.contains(ladybug.getName()))).toList()));
	}
}
