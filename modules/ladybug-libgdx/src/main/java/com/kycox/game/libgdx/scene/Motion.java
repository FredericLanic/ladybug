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
package com.kycox.game.libgdx.scene;

import static com.kycox.game.tools.GameMainConstants.PACE;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * Le glissement des personnages entre deux battements (porté de
 * {@code motion.ts}) : l'écran dessine plus souvent que le jeu ne bat.
 */
final class Motion {
	private static final long BEAT_NANOS = TimeUnit.MILLISECONDS.toNanos(PACE);
	/** Le plus grand pas d'un personnage en un battement ; au-delà, il a sauté. */
	private static final int MAX_STEP = Collections.max(GameMainConstants.VALID_SPEEDS);

	private GameSnapshot target;
	private Map<String, Position> targets = Map.of();
	private Map<String, Point> starts = Map.of();
	private long since;

	static String ladybugKey(String name) {
		// aucun nom de fantôme ne contient « : »
		return "ladybug:" + name;
	}

	/**
	 * @param next     la photo du battement
	 * @param dueNanos l'heure à laquelle ce battement était prévu
	 */
	void receive(GameSnapshot next, long dueNanos) {
		var nextTargets = positionsOf(next);
		var nextStarts = new HashMap<String, Point>();
		var glides = target != null && sameScene(target, next);
		nextTargets.forEach((key, to) -> {
			var last = targets.get(key);
			// on repart de ce qui est à l'écran ; téléportation ou réapparition : saut net
			nextStarts.put(key, glides && last != null && isOneStep(last, to) ? at(key, dueNanos)
			        : new Point(to.x(), to.y()));
		});
		target = next;
		targets = nextTargets;
		starts = nextStarts;
		since = dueNanos;
	}

	/** La dernière photo reçue. */
	GameSnapshot target() {
		return target;
	}

	/** Où dessiner ce personnage à cette heure. */
	Point at(String key, long nowNanos) {
		var from = starts.get(key);
		var to = targets.get(key);
		var done = Math.clamp((float) (nowNanos - since) / BEAT_NANOS, 0f, 1f);
		return new Point(from.x() + (to.x() - from.x()) * done, from.y() + (to.y() - from.y()) * done);
	}

	private static Map<String, Position> positionsOf(GameSnapshot snapshot) {
		var positions = new HashMap<String, Position>();
		snapshot.ladybugs().forEach(ladybug -> positions.put(ladybugKey(ladybug.name()), ladybug.position()));
		snapshot.ghosts().forEach(ghost -> positions.put(ghost.name(), ghost.position()));
		return positions;
	}

	/** Nouveau labyrinthe, niveau ou écran : rien ne glisse de l'un à l'autre. */
	private static boolean sameScene(GameSnapshot previous, GameSnapshot next) {
		return previous.maze().layoutVersion() == next.maze().layoutVersion() && previous.numLevel() == next.numLevel()
		        && previous.status() == next.status();
	}

	private static boolean isOneStep(Position from, Position to) {
		return Math.abs(to.x() - from.x()) <= MAX_STEP && Math.abs(to.y() - from.y()) <= MAX_STEP;
	}
}
