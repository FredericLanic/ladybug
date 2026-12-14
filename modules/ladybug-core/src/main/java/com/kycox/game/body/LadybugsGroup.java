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
import com.kycox.game.tools.Position;
import lombok.Getter;

import java.util.Comparator;
import java.util.List;

/** Les Ladybug d'une partie, comme {@link GhostsGroup} pour les fantômes. */
public class LadybugsGroup {
	@Getter
	private final List<Ladybug> ladybugs;

	/**
	 * @param ladybugs les Ladybug de la partie, au moins un
	 * @throws IllegalArgumentException si la liste est vide
	 */
	public LadybugsGroup(List<Ladybug> ladybugs) {
		if (ladybugs.isEmpty()) {
			throw new IllegalArgumentException("A game needs at least one Ladybug");
		}
		this.ladybugs = List.copyOf(ladybugs);
	}

	/**
	 * Le Ladybug en vie le plus proche de cette position ; à égalité, le premier de
	 * la liste. Si aucun n'est en vie, le premier : les fantômes ont toujours un
	 * Ladybug à regarder.
	 *
	 * @param position la position, en points à l'écran
	 * @return le Ladybug visé
	 */
	public Ladybug nearestTo(Position position) {
		return ladybugs.stream().filter(Ladybug::isAllowedToDoActions)
		        .min(Comparator.comparingDouble(ladybug -> ladybug.getPosition().distance(position)))
		        .orElseGet(() -> ladybugs.get(0));
	}

	/**
	 * Calcule les actions de chaque Ladybug pour ce battement. Deux Ladybug sur la
	 * même case ne la mangent qu'une fois : le premier de la liste l'emporte.
	 *
	 * @param maze le labyrinthe
	 */
	public void setActions(Maze maze) {
		var claimed = new HashSet<ScreenBlock>();
		ladybugs.forEach(ladybug -> {
			ladybug.setActions(maze);
			ladybug.claimFood(claimed);
		});
	}

	/** Les Ladybug qui ont encore une vie, dans l'ordre de la liste. */
	public List<Ladybug> inPlay() {
		return ladybugs.stream().filter(ladybug -> !ladybug.isEliminated()).toList();
	}
}
