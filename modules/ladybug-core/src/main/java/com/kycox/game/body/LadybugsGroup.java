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
package com.kycox.game.body;

import com.kycox.game.maze.ScreenBlock;
import com.kycox.game.maze.Maze;
import java.util.HashSet;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.body.ladybug.LadybugPilot;
import com.kycox.game.input.ComputerDriver;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Les Ladybug d'une partie, comme {@link GhostsGroup} pour les fantômes. */
public class LadybugsGroup {
	/** Tous les Ladybug connus, en jeu ou non. */
	private final List<Ladybug> all;
	/** Combien de Ladybug jouent : les premiers de la liste. */
	private int activeCount;
	/** Le cerveau des Ladybug de l'ordinateur. */
	private final LadybugPilot pilot = new LadybugPilot();

	/**
	 * @param ladybugs les Ladybug de la partie, au moins un
	 * @throws IllegalArgumentException si la liste est vide
	 */
	public LadybugsGroup(List<Ladybug> ladybugs) {
		if (ladybugs.isEmpty()) {
			throw new IllegalArgumentException("A game needs at least one Ladybug");
		}
		this.all = List.copyOf(ladybugs);
		this.activeCount = all.size();
	}

	/**
	 * Les Ladybug de la partie : les premiers de la liste, autant que le nombre
	 * choisi. Les autres n'existent pas pour le jeu (fantômes, score, sons, vue).
	 *
	 * @return les Ladybug en jeu, au moins un
	 */
	public List<Ladybug> getLadybugs() {
		return all.subList(0, activeCount);
	}

	/**
	 * @param name le nom du Ladybug
	 * @return le Ladybug en jeu qui porte ce nom, s'il y en a un
	 */
	public Optional<Ladybug> inPlayNamed(String name) {
		return getLadybugs().stream().filter(ladybug -> ladybug.getName().equals(name)).findFirst();
	}

	/**
	 * Choisit combien de Ladybug jouent, avant le départ d'une partie.
	 *
	 * @param count le nombre de Ladybug en jeu
	 * @throws IllegalArgumentException si le nombre est inférieur à 1 ou dépasse les Ladybug connus
	 */
	public void setActiveCount(int count) {
		if (count < 1 || count > all.size()) {
			throw new IllegalArgumentException("Ladybug count must be between 1 and " + all.size() + " : " + count);
		}
		this.activeCount = count;
	}

	/**
	 * Donne cette couleur au Ladybug de ce rang. Si un autre Ladybug (en jeu ou non)
	 * l'avait, il prend l'ancienne couleur du premier : les couleurs restent toutes
	 * différentes. Le nom du Ladybug, lui, ne change pas : il désigne la place.
	 *
	 * @param seat  le rang du Ladybug en jeu, à partir de 0
	 * @param color la couleur voulue
	 * @return faux, sans rien changer, si ce rang n'est pas en jeu
	 */
	public boolean chooseColor(int seat, LadybugColor color) {
		if (seat < 0 || seat >= activeCount) {
			return false;
		}
		var chosen = all.get(seat);
		all.stream().filter(other -> other != chosen && other.getColor() == color).findFirst()
		        .ifPresent(other -> other.setColor(chosen.getColor()));
		chosen.setColor(color);
		return true;
	}

	/** @return les noms de tous les Ladybug connus, en jeu ou non */
	public List<String> names() {
		return all.stream().map(Ladybug::getName).toList();
	}

	/** @return le nombre de Ladybug connus, donc le plus grand nombre possible en jeu */
	public int capacity() {
		return all.size();
	}

	/**
	 * Le Ladybug en vie le plus proche de cette position, de préférence parmi ceux qui ne
	 * clignotent pas (un Ladybug protégé n'est pas poursuivi) ; à égalité, le premier de
	 * la liste. S'ils clignotent tous, le plus proche d'eux ; si aucun n'est en vie, le
	 * premier : les fantômes ont toujours un Ladybug à regarder.
	 *
	 * @param position la position, en points à l'écran
	 * @return le Ladybug visé
	 */
	public Ladybug nearestTo(Position position) {
		var alive = getLadybugs().stream().filter(Ladybug::isAllowedToDoActions).toList();
		var chasable = alive.stream().filter(ladybug -> !ladybug.isProtected()).toList();
		return (chasable.isEmpty() ? alive : chasable).stream()
		        .min(Comparator.comparingDouble(ladybug -> ladybug.getPosition().distance(position)))
		        .orElseGet(() -> getLadybugs().get(0));
	}

	/**
	 * Calcule les actions de chaque Ladybug pour ce battement. Deux Ladybug sur la
	 * même case ne la mangent qu'une fois : le premier de la liste l'emporte.
	 *
	 * @param maze le labyrinthe
	 */
	public void setActions(Maze maze) {
		var claimed = new HashSet<ScreenBlock>();
		getLadybugs().forEach(ladybug -> {
			ladybug.setActions(maze);
			ladybug.claimFood(claimed);
		});
	}

	/**
	 * Les Ladybug de l'ordinateur choisissent leur direction pour ce battement, comme
	 * un joueur qui appuie sur une touche. Ceux qu'un joueur dirige, et ceux qui
	 * agonisent, ne sont pas touchés.
	 *
	 * @param ghosts les fantômes de la partie
	 * @param maze   le labyrinthe
	 */
	public void pilotComputed(GhostsGroup ghosts, Maze maze) {
		getLadybugs().stream().filter(l -> l.isComputed() && l.isAllowedToDoActions()).forEach(l -> {
			var direction = pilot.decide(l, ghosts.getGhosts(), getLadybugs(), maze);
			if (!direction.equals(GameMainConstants.POINT_ZERO)) {
				ComputerDriver.drive(l.getPlayerInput(), direction);
			}
		});
	}

	/**
	 * Les vies d'un Ladybug comptent quand un joueur le dirige. Sans aucun Ladybug de
	 * joueur, elles comptent pour tous, sinon la partie ne finirait jamais.
	 *
	 * @param ladybug un Ladybug de la partie
	 * @return vrai s'il perd et gagne des vies
	 */
	public boolean countsLives(Ladybug ladybug) {
		return !ladybug.isComputed() || getLadybugs().stream().allMatch(Ladybug::isComputed);
	}

	/** La partie est perdue quand aucun Ladybug dont les vies comptent ne reste en jeu. */
	public boolean isGameLost() {
		return inPlay().stream().noneMatch(this::countsLives);
	}

	/** Les Ladybug qui ont encore une vie, dans l'ordre de la liste. */
	public List<Ladybug> inPlay() {
		return getLadybugs().stream().filter(ladybug -> !ladybug.isEliminated()).toList();
	}
}
