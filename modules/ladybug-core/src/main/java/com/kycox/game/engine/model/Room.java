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
package com.kycox.game.engine.model;

import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ladybug.Ladybug;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Les règles de la salle d'attente : qui est là, avec quel personnage, et quand
 * la partie peut partir. Un membre est un identifiant : un compte sur le
 * serveur, un appareil sur un poste.
 *
 * <ul>
 * <li>le premier arrivé est l'<b>organisateur</b> ; s'il part, le suivant le
 * remplace ;</li>
 * <li>chacun reçoit le premier personnage libre, Ladybug d'abord, tant que le
 * nombre attendu n'est pas atteint ; les autres regardent ;</li>
 * <li>chaque joueur confirme son personnage ; en changer annule la
 * confirmation ;</li>
 * <li>la partie peut partir quand au moins un joueur tient un Ladybug et que tous
 * les joueurs sont prêts ; les Ladybug que personne ne tient sont pilotés par
 * l'ordinateur ;</li>
 * <li>pendant la partie, les choix sont figés ; elle doit s'arrêter quand un camp
 * (Ladybug ou fantômes) qui avait des joueurs au lancement n'en a plus ;</li>
 * <li>après une partie, chacun confirme de nouveau.</li>
 * </ul>
 *
 * <p>La salle décide, elle n'envoie rien et ne pilote pas la partie. À n'appeler
 * que sur le fil du jeu.
 */
public class Room {

	/** La réponse à la demande d'un membre. */
	public enum Result {
		REFUSED, UNCHANGED, CHANGED
	}

	/** Un membre, tel qu'on le montre ; {@code character} est {@code null} s'il regarde. */
	public record Member(String id, String character, boolean ready, boolean organizer) {
	}

	private final ConnectedPlayers players;
	private final LadybugsGroup ladybugs;
	private final Supplier<List<String>> ghostNames;
	private final int maxPlayersWithOneLadybug;

	private final Set<String> members = new LinkedHashSet<>();
	/** Ceux qui ont demandé à regarder : on ne leur redonne pas de personnage. */
	private final Set<String> watchers = new LinkedHashSet<>();
	/** Les joueurs qui ont confirmé leur personnage. */
	private final Set<String> readyMembers = new LinkedHashSet<>();
	/** Au lancement, des joueurs tenaient un Ladybug : s'il n'en reste plus, la partie s'arrête. */
	private boolean humanLadybugsAtLaunch;
	/** Au lancement, des joueurs tenaient un fantôme : s'il n'en reste plus, la partie s'arrête. */
	private boolean humanGhostsAtLaunch;
	private int expectedPlayers;
	private boolean inGame;

	/**
	 * @param ladybugs   les Ladybug connus ; ceux qui sont en jeu sont des personnages à choisir
	 * @param ghostNames les fantômes de la partie
	 * @param maxPlayers un Ladybug et les fantômes jouables par des humains : chaque
	 *                   Ladybug de plus en jeu ajoute une place
	 */
	public Room(ConnectedPlayers players, LadybugsGroup ladybugs, Supplier<List<String>> ghostNames, int maxPlayers) {
		this.players = players;
		this.ladybugs = ladybugs;
		this.ghostNames = ghostNames;
		this.maxPlayersWithOneLadybug = maxPlayers;
	}

	/** Le membre entre ; hors partie, il reçoit un personnage libre. */
	public void join(String member) {
		members.add(member);
		if (!inGame) {
			fillSeats();
		}
	}

	/**
	 * Le membre part et libère son personnage. En pleine partie, l'ordinateur prend
	 * le relais de son Ladybug.
	 *
	 * @return faux s'il n'était pas dans la salle : rien ne change
	 */
	public boolean leave(String member) {
		if (!members.remove(member)) {
			return false;
		}
		watchers.remove(member);
		readyMembers.remove(member);
		if (inGame) {
			players.characterOf(member).flatMap(this::ladybugNamed).ifPresent(ladybug -> ladybug.setComputed(true));
		}
		players.leave(member);
		if (members.isEmpty()) {
			expectedPlayers = 0;
		} else if (!inGame) {
			fillSeats();
		}
		return true;
	}

	/**
	 * Le membre prend un personnage ({@code null} : il regarde).
	 *
	 * @return {@link Result#REFUSED} s'il n'est pas dans la salle, pendant une
	 *         partie, si la salle est complète ou si le personnage n'est pas libre
	 */
	public Result choose(String member, String character) {
		var previous = players.characterOf(member);
		var newSeat = character != null && previous.isEmpty();
		if (!members.contains(member) || inGame || newSeat && !hasFreeSeat() || !players.choose(member, character)) {
			return Result.REFUSED;
		}
		if (character == null) {
			watchers.add(member);
			// la place rendue revient à quelqu'un qui attend
			fillSeats();
		} else {
			watchers.remove(member);
		}
		if (Objects.equals(previous.orElse(null), character)) {
			return Result.UNCHANGED;
		}
		readyMembers.remove(member);
		return Result.CHANGED;
	}

	/**
	 * Le joueur confirme son personnage, ou retire sa confirmation.
	 *
	 * @return {@link Result#REFUSED} pendant une partie ou si le membre n'a pas de
	 *         personnage
	 */
	public Result ready(String member, boolean ready) {
		if (inGame || players.characterOf(member).isEmpty()) {
			return Result.REFUSED;
		}
		var changed = ready ? readyMembers.add(member) : readyMembers.remove(member);
		return changed ? Result.CHANGED : Result.UNCHANGED;
	}

	/**
	 * Le nombre de joueurs attendus.
	 *
	 * @return faux si le membre ne peut pas régler la partie ou si le nombre est
	 *         impossible
	 */
	public boolean expect(String member, int count) {
		if (!canSetUp(member) || count < 1 || count > maxPlayers()) {
			return false;
		}
		expectedPlayers = count;
		freeExtraSeats();
		fillSeats();
		return true;
	}

	/** Seul l'organisateur règle la partie, et seulement avant qu'elle ne commence. */
	public boolean canSetUp(String member) {
		return !inGame && isOrganizer(member);
	}

	/**
	 * À appeler quand le nombre de Ladybug en jeu vient de changer : ceux qui
	 * tenaient un Ladybug devenu inutile le rendent, et les places sont revues.
	 */
	public void adaptToLadybugCount() {
		members.stream().filter(member -> players.characterOf(member).filter(this::isOutOfPlay).isPresent())
		        .forEach(member -> {
			        readyMembers.remove(member);
			        players.leave(member);
		        });
		if (expectedPlayers > maxPlayers()) {
			expectedPlayers = maxPlayers();
		}
		freeExtraSeats();
		fillSeats();
	}

	/** Vrai si ce membre peut lancer la partie. */
	public boolean canLaunch(String member) {
		return isOrganizer(member) && canStart();
	}

	/**
	 * Au moins un joueur tient un Ladybug (la couleur importe peu) et chaque joueur
	 * installé a confirmé son personnage.
	 */
	public boolean canStart() {
		return !inGame && membersHoldingLadybug() > 0
		        && members.stream().filter(member -> players.characterOf(member).isPresent())
		                .allMatch(readyMembers::contains);
	}

	/**
	 * La partie commence. Tout Ladybug qu'aucun joueur ne tient est piloté par
	 * l'ordinateur, et la salle retient quels camps ont des joueurs.
	 */
	public void launch() {
		ladybugs.getLadybugs().forEach(ladybug -> ladybug.setComputed(!isHeldByAMember(ladybug.getName())));
		humanLadybugsAtLaunch = membersHoldingLadybug() > 0;
		humanGhostsAtLaunch = !heldGhosts().isEmpty();
		inGame = true;
	}

	/**
	 * La partie est finie : l'ordinateur rend les Ladybug et reprend les fantômes,
	 * les places sont redistribuées et chacun confirme de nouveau.
	 */
	public void endGame() {
		inGame = false;
		readyMembers.clear();
		players.releaseGhosts();
		ladybugs.getLadybugs().forEach(ladybug -> ladybug.setComputed(false));
		fillSeats();
	}

	public boolean isInGame() {
		return inGame;
	}

	/** Vrai si, pendant la partie, un camp qui avait des joueurs n'en a plus. */
	public boolean mustStop() {
		return inGame && (humanLadybugsAtLaunch && membersHoldingLadybug() == 0
		        || humanGhostsAtLaunch && heldGhosts().isEmpty());
	}

	/** Les membres, dans l'ordre d'arrivée. */
	public List<Member> members() {
		return members.stream().map(member -> new Member(member, players.characterOf(member).orElse(null),
		        readyMembers.contains(member), isOrganizer(member))).toList();
	}

	/** Les fantômes tenus par des membres, dans l'ordre d'arrivée de ceux-ci. */
	public List<String> heldGhosts() {
		return heldCharacters().stream().filter(character -> !players.isLadybug(character)).toList();
	}

	/** Les personnages de la partie : les Ladybug en jeu, puis les fantômes. */
	public List<String> characters() {
		var characters = new ArrayList<>(ladybugNames());
		characters.addAll(ghostNames.get());
		return characters;
	}

	/** Zéro tant que l'organisateur n'a pas choisi. */
	public int expectedPlayers() {
		return expectedPlayers;
	}

	/** Un Ladybug de plus en jeu, c'est une place de plus. */
	public int maxPlayers() {
		return maxPlayersWithOneLadybug - 1 + ladybugs.getLadybugs().size();
	}

	/**
	 * Les premiers arrivés ont reçu un personnage avant que le nombre soit choisi :
	 * les derniers arrivés en trop le rendent. Les Ladybug restent pris.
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

	/** Le membre prend le premier personnage qu'on lui accorde ; sinon, il regarde. */
	private void seat(String member, List<String> characters) {
		for (var character : characters) {
			if (players.choose(member, character)) {
				return;
			}
		}
	}

	private List<String> heldCharacters() {
		return members.stream().map(players::characterOf).flatMap(Optional::stream).toList();
	}

	private boolean isHeldByAMember(String character) {
		return heldCharacters().contains(character);
	}

	private long membersHoldingLadybug() {
		return heldCharacters().stream().filter(players::isLadybug).count();
	}

	private Optional<Ladybug> ladybugNamed(String name) {
		return ladybugs.getLadybugs().stream().filter(ladybug -> ladybug.getName().equals(name)).findFirst();
	}

	/** Les noms des Ladybug en jeu, dans l'ordre : le premier est {@link PlayerInputs#LADYBUG_NAME}. */
	private List<String> ladybugNames() {
		return ladybugs.getLadybugs().stream().map(Ladybug::getName).toList();
	}

	/** Un Ladybug que la partie n'utilise plus : le joueur qui le tenait le rend. */
	private boolean isOutOfPlay(String character) {
		return !ladybugNames().contains(character) && ladybugs.names().contains(character);
	}

	private long seated() {
		return heldCharacters().size();
	}

	private boolean hasFreeSeat() {
		return expectedPlayers == 0 || seated() < expectedPlayers;
	}

	private boolean isOrganizer(String member) {
		return members.stream().findFirst().filter(member::equals).isPresent();
	}
}
