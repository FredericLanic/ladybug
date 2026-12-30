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
package com.kycox.game.assembly;

import java.util.List;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.body.ghost.GhostSpeedPolicy;
import com.kycox.game.body.ghost.RageSpeed;
import com.kycox.game.body.ghost.StandardSpeed;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.constant.ghost.GhostBehaviour;
import com.kycox.game.tools.maths.DifficultyScale;
import com.kycox.game.tools.maths.GhostSensitiveBehaviour;
import com.kycox.game.tools.maths.RageSpeedIndex;
import com.kycox.game.tools.maths.SpeedFunction;

/**
 * Les personnages du jeu et leurs réglages, les mêmes que dans
 * {@code application-context.xml}.
 */
record Characters(GhostsGroup ghosts, LadybugsGroup ladybugs) {

	private static final double GHOST_LOWEST_SPEED = 2;
	private static final double LADYBUG_LOWEST_SPEED = 4;
	private static final double SENSITIVITY_LOW_LIMIT = 20;
	private static final double SENSITIVITY_HIGH_LIMIT = 70;
	/** Seuil de la rage de Krok (en % de gommes mangées) au dernier niveau. */
	private static final double RAGE_THRESHOLD = 65;
	private static final int ZORG_ATTACK_DISTANCE = 96;
	private static final int BLUB_ATTACK_DISTANCE = 120;

	static Characters create(DifficultyScale difficulty) {
		var ladybugSpeed = speedFunction(LADYBUG_LOWEST_SPEED, difficulty);
		return new Characters(ghosts(difficulty, ladybugSpeed), ladybugs(ladybugSpeed));
	}

	/** Le Ladybug du joueur en solo : le premier du groupe. */
	Ladybug firstLadybug() {
		return ladybugs.getLadybugs().get(0);
	}

	private static GhostsGroup ghosts(DifficultyScale difficulty, SpeedFunction ladybugSpeed) {
		var zorg = ghost("Zorg", GhostColor.ORANGE, GhostBehaviour.CALM,
		        new StandardSpeed(StandardSpeed.Mode.NORMAL), difficulty);
		zorg.setMaximumAttackDist(ZORG_ATTACK_DISTANCE);
		var krok = ghost("Krok", GhostColor.RED, GhostBehaviour.AGGRESSIVE, rageSpeed(difficulty, ladybugSpeed),
		        difficulty);
		var blub = ghost("Blub", GhostColor.CYAN, GhostBehaviour.CALM, slowerSpeed(), difficulty);
		blub.setMaximumAttackDist(BLUB_ATTACK_DISTANCE);
		var fizz = ghost("Fizz", GhostColor.PINK, GhostBehaviour.SMART, slowerSpeed(), difficulty);
		var group = new GhostsGroup();
		group.setGhosts(List.of(zorg, krok, blub, fizz));
		return group;
	}

	private static Ghost ghost(String name, GhostColor color, GhostBehaviour behaviour, GhostSpeedPolicy speedPolicy,
	        DifficultyScale difficulty) {
		var ghost = new Ghost();
		ghost.setName(name);
		ghost.setSpeedPolicy(speedPolicy);
		ghost.setColor(color);
		ghost.setBehaviour(behaviour);
		ghost.setSpeedFunction(speedFunction(GHOST_LOWEST_SPEED, difficulty));
		ghost.setSensitiveBehaviour(sensitiveBehaviour(difficulty));
		return ghost;
	}

	private static GhostSpeedPolicy slowerSpeed() {
		return new StandardSpeed(StandardSpeed.Mode.MINUS);
	}

	private static GhostSpeedPolicy rageSpeed(DifficultyScale difficulty, SpeedFunction ladybugSpeed) {
		var rage = new RageSpeedIndex();
		rage.setMinimumThreshold(RAGE_THRESHOLD);
		rage.setDifficultyScale(difficulty);
		return new RageSpeed(slowerSpeed(), rage, ladybugSpeed);
	}

	private static SpeedFunction speedFunction(double lowLimit, DifficultyScale difficulty) {
		var speedFunction = new SpeedFunction();
		speedFunction.setLowLimit(lowLimit);
		speedFunction.setDifficultyScale(difficulty);
		speedFunction.init();
		return speedFunction;
	}

	private static GhostSensitiveBehaviour sensitiveBehaviour(DifficultyScale difficulty) {
		var sensitiveBehaviour = new GhostSensitiveBehaviour();
		sensitiveBehaviour.setLowLimit(SENSITIVITY_LOW_LIMIT);
		sensitiveBehaviour.setHighLimit(SENSITIVITY_HIGH_LIMIT);
		sensitiveBehaviour.setDifficultyScale(difficulty);
		return sensitiveBehaviour;
	}

	/** Les quatre Ladybug connus ; un seul joue tant que la salle n'a pas réglé le nombre. */
	private static LadybugsGroup ladybugs(SpeedFunction speedFunction) {
		// le premier garde son nom d'origine, « Ladybug »
		var group = new LadybugsGroup(List.of(ladybug(LadybugColor.BLUE, speedFunction),
		        ladybug("Paprika", LadybugColor.RED, speedFunction),
		        ladybug("Pickle", LadybugColor.GREEN, speedFunction),
		        ladybug("Bubulle", LadybugColor.PURPLE, speedFunction)));
		group.setActiveCount(1);
		return group;
	}

	private static Ladybug ladybug(String name, LadybugColor color, SpeedFunction speedFunction) {
		var ladybug = ladybug(color, speedFunction);
		ladybug.setName(name);
		return ladybug;
	}

	private static Ladybug ladybug(LadybugColor color, SpeedFunction speedFunction) {
		var ladybug = new Ladybug();
		ladybug.setSpeedFunction(speedFunction);
		ladybug.setColor(color);
		return ladybug;
	}
}
