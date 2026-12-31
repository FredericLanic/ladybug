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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.snapshot.LadybugSnapshot;

/** Bouche, agonie et clignotements (porté de {@code animation.ts}). */
final class Poses {
	/** La durée d'une image animée : trois battements, comme au bureau. */
	static final long POSE_MS = 3L * PACE;
	/** La pulsation d'une porte : deux fois par seconde. */
	private static final long PULSE_MS = 500;
	/** La bouche s'ouvre et se referme. */
	private static final List<String> MOUTH = List.of("ladybug", "ladybugUp1", "ladybugUp2", "ladybugUp1", "ladybug");
	/** L'agonie, répartie sur toute la durée du son ; ensuite Ladybug disparaît. */
	private static final List<String> AGONY = List.of("ladybug", "ladybugUp1", "ladybugUp2", "ladybugUp3",
	        "ladybugUp4", "ladybugUp5", "ladybugUp6", "ladybugUp7", "ladybugUp8", "ladybugUp9");

	private final Map<String, Long> agonySince = new HashMap<>();

	/** Note le début de l'agonie de chaque Ladybug mourant. */
	void receive(List<LadybugSnapshot> ladybugs, long nowMillis) {
		for (var ladybug : ladybugs) {
			if (ladybug.status() == LadybugStatus.DYING) {
				agonySince.putIfAbsent(ladybug.name(), nowMillis);
			} else {
				agonySince.remove(ladybug.name());
			}
		}
	}

	Animation at(List<LadybugSnapshot> ladybugs, long nowMillis) {
		// l'horloge peut être négative : division et reste arrondis vers le bas
		var step = Math.floorDiv(nowMillis, POSE_MS);
		var poses = new HashMap<String, String>();
		for (var ladybug : ladybugs) {
			var since = agonySince.get(ladybug.name());
			if (since == null) {
				poses.put(ladybug.name(), MOUTH.get(Math.floorMod(step, MOUTH.size())));
			} else if (nowMillis - since < ladybug.agonyDuration()) {
				poses.put(ladybug.name(),
				        AGONY.get((int) ((nowMillis - since) * AGONY.size() / ladybug.agonyDuration())));
			}
		}
		var pulse = (float) (0.5 - 0.5 * Math.cos(2 * Math.PI * nowMillis / PULSE_MS));
		return new Animation(poses, Math.floorMod(step, 2) == 1, pulse);
	}
}
