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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Repère, d'un appel à l'autre, les fantômes humains que l'ordinateur vient de
 * reprendre (leur joueur n'a plus de vie) et ceux qu'il vient de rendre. Chaque
 * passage n'est signalé qu'une fois. À chacun, ensuite, d'en prévenir le joueur
 * à sa façon.
 */
public class GhostTakeoverWatch {

	/** Ce qui vient d'arriver à un fantôme. */
	public enum Kind {
		TAKEN_OVER, RETURNED
	}

	/** Le passage d'un fantôme à l'ordinateur, ou son retour à son joueur. */
	public record Change(String ghost, Kind kind) {
	}

	private final Predicate<String> isTakenOver;
	/** Les fantômes repris déjà signalés. */
	private final Set<String> reportedTakenOver = new HashSet<>();

	/** @param isTakenOver dit si l'ordinateur tient le fantôme de ce nom à la place de son joueur */
	public GhostTakeoverWatch(Predicate<String> isTakenOver) {
		this.isTakenOver = isTakenOver;
	}

	/**
	 * @param humanGhosts les fantômes tenus par des joueurs
	 * @return les passages depuis le dernier appel, dans l'ordre des fantômes reçus
	 */
	public List<Change> changes(List<String> humanGhosts) {
		var changes = new ArrayList<Change>();
		for (var ghost : humanGhosts) {
			var takenOver = isTakenOver.test(ghost);
			if (takenOver && reportedTakenOver.add(ghost)) {
				changes.add(new Change(ghost, Kind.TAKEN_OVER));
			} else if (!takenOver && reportedTakenOver.remove(ghost)) {
				changes.add(new Change(ghost, Kind.RETURNED));
			}
		}
		return changes;
	}

	/** Une nouvelle partie commence : plus rien n'a été signalé. */
	public void reset() {
		reportedTakenOver.clear();
	}
}
