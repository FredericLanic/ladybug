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
 * La salle d'attente (étape W6a), une seule pour tout le serveur : qui est là,
 * avec quel personnage, et quand la partie part.
 *
 * <p>Les règles :
 * <ul>
 * <li>le premier arrivé est l'<b>organisateur</b> ; s'il part, le suivant le
 * remplace ;</li>
 * <li>chacun reçoit le premier personnage libre, Ladybug d'abord, tant que le
 * nombre attendu n'est pas atteint ; les autres regardent ;</li>
 * <li>quand le nombre choisi par l'organisateur est atteint et que quelqu'un
 * tient Ladybug, la partie part après {@value #COUNTDOWN_SECONDS} secondes ;</li>
 * <li>après une partie, rien ne repart tout seul : le décompte ne s'arme qu'à un
 * changement dans la salle.</li>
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

	public void join(String account) {
		gameLoop.submit(() -> {
			members.add(account);
			if (!gameRunning) {
				fillSeats();
			}
			changed();
		});
	}

	/** Le compte s'est déconnecté : son personnage est libéré. */
	public void leave(String account) {
		gameLoop.submit(() -> {
			members.remove(account);
			watchers.remove(account);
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
	 * @param onRefused appelé, sur le fil du jeu, pendant une partie, si la salle
	 *                  est complète ou si le personnage n'est pas libre
	 */
	public void choose(String account, String character, Runnable onRefused) {
		gameLoop.submit(() -> {
			var previous = players.characterOf(account);
			var newSeat = character != null && previous.isEmpty();
			if (gameRunning || newSeat && !hasFreeSeat() || !players.choose(account, character)) {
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
	 * Lancer sans attendre : accepté de l'organisateur, depuis l'écran de
	 * présentation, si quelqu'un tient Ladybug.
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
		if (gameRunning) {
			if (gameModel.isProgramPresentation()) {
				gameRunning = false;
				fillSeats();
				publish();
			}
		} else if (countdownBeats > 0 && gameModel.isProgramPresentation()) {
			countdownBeats--;
			if (countdownBeats == 0) {
				gameLoop.submit(this::launchIfComplete);
			} else if (countdownBeats % BEATS_PER_SECOND == 0) {
				publish();
			}
		}
	}

	private void launchIfComplete() {
		if (isComplete() && gameModel.isProgramPresentation()) {
			launch();
		}
	}

	private void launch() {
		countdownBeats = 0;
		gameRunning = true;
		publish();
		gameModel.startWithHumanGhosts(players.humanGhosts());
	}

	/** La salle a changé : le décompte est armé ou annulé, puis tous sont prévenus. */
	private void changed() {
		countdownBeats = !gameRunning && isComplete() ? COUNTDOWN_SECONDS * BEATS_PER_SECOND : 0;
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
			players.leave(extras.remove(extras.size() - 1));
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

	private boolean canStart() {
		return !gameRunning && members.stream().map(players::characterOf)
		        .anyMatch(character -> character.filter(PlayerInputs.LADYBUG::equals).isPresent());
	}

	private boolean isComplete() {
		return expectedPlayers > 0 && seated() >= expectedPlayers && canStart();
	}

	private boolean isOrganizer(String account) {
		return members.stream().findFirst().filter(account::equals).isPresent();
	}

	private void publish() {
		var list = members.stream().map(member -> new ServerMessage.Player(member,
		        players.characterOf(member).orElse(null), false, isOrganizer(member))).toList();
		var countdown = (countdownBeats + BEATS_PER_SECOND - 1) / BEATS_PER_SECOND;
		publisher.accept(new ServerMessage.LobbyState(list, characters(), canStart(), expectedPlayers, maxPlayers,
		        countdown));
	}
}
