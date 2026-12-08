/**
  Copyright (C) 2021  Frédéric Lanic frederic.lanic@outlook.fr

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
package com.kycox.game.engine.score;

import com.kycox.game.snapshot.MessageType;
import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.constant.fruits.Fruits;
import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Component;

@Component
public class Score {
	private final Fruits fruits;
	@Getter
	private int incrementScore;
	@Getter
	@Setter
	private int oldScore = -1;
	@Getter
	private int score;

	public Score(Fruits fruits) {
		this.fruits = fruits;
	}

	public void addScore(int incrementScore) {
		this.score += incrementScore;
		this.incrementScore += incrementScore;
	}

	public int getNbrPointsForNewLife() {
		return GameMainConstants.NBR_POINTS_FOR_NEW_LIFE;
	}

	public void init() {
		initIncrementScore();
		score = 0;
	}

	public void initIncrementScore() {
		incrementScore = 0;
	}

	/**
	 * FIXME : on doit sortir cette méthode du score.
	 */
	private void setMessages(GhostsGroup ghostsGroup, Ladybug ladybug, GroupMessages groupMessages,
	        boolean hiddenPointEaten) {
		// Ladybug digère et elle laisse tout derrière elle :/
//		if (ladybug.isEatenAPoint() && !ladybug.isEatenAMegaPoint() && !ladybug.isToBeTeleported()
//		        && ghostsGroup.getNbrEatenGhosts() == 0) {
//			groupMessages.add(ladybug.getPosition(), "💩", MessageType.STRING);
//		}
		if (ladybug.isEatenAMegaPoint()) {
			groupMessages.add(ladybug.getPosition(), Integer.toString(GameMainConstants.SCORE_MEGA_POINT), MessageType.POINT);
		}
		if (hiddenPointEaten) {
			groupMessages.add(ladybug.getPosition(), Integer.toString(GameMainConstants.SCORE_HIDDEN_POINT),
			        MessageType.POINT);
		}
		if (ladybug.isToBeTeleported()) {
			groupMessages.add(ladybug.getPosition(), Integer.toString(GameMainConstants.SCORE_TELEPORT_POINT),
			        MessageType.POINT);
		}
		if (ladybug.hasEatenAFruit()) {
			groupMessages.add(ladybug.getPosition(),
			        Integer.toString(fruits.getScoreFruitById(ladybug.getEatenAIdRefFruit())), MessageType.POINT);
		}
		ghostsGroup.getGhosts().stream().filter(g -> g.getGhostActions().isEatenByLadybug())
		        .forEach(g -> groupMessages.add(g.getPosition(), Integer.toString(GameMainConstants.SCORE_EATEN_GHOST),
		                MessageType.POINT));
	}

	private void setScore(GhostsGroup ghostsGroup, Ladybug ladybug, boolean hiddenPointEaten) {
		if (hiddenPointEaten) {
			addScore(GameMainConstants.SCORE_HIDDEN_POINT);
		} else if (ladybug.isEatenAPoint()) {
			addScore(GameMainConstants.SCORE_SIMPLE_POINT);
		}
		if (ladybug.isEatenAMegaPoint()) {
			addScore(GameMainConstants.SCORE_MEGA_POINT);
		}
		if (ladybug.isToBeTeleported()) {
			addScore(GameMainConstants.SCORE_TELEPORT_POINT);
		}
		if (ladybug.hasEatenAFruit()) {
			addScore(fruits.getScoreFruitById(ladybug.getEatenAIdRefFruit()));
		}

		addScore(ghostsGroup.getNbrEatenGhosts() * GameMainConstants.SCORE_EATEN_GHOST);
	}

	/**
	 * Adjust the score number
	 */
	public void setScoreAndMessages(GhostsGroup ghostsGroup, Ladybug ladybug, GroupMessages groupMessages) {
		setScoreAndMessages(ghostsGroup, ladybug, groupMessages, cell -> false);
	}

	/**
	 * Comme ci-dessus, mais une gomme simple mangée dans une zone cachée (chemins cachés)
	 * est un bonus : {@link GameMainConstants#SCORE_HIDDEN_POINT} points au lieu d'un, avec
	 * son message.
	 *
	 * @param isHiddenCell dit si une case est dans une zone cachée
	 */
	public void setScoreAndMessages(GhostsGroup ghostsGroup, Ladybug ladybug, GroupMessages groupMessages,
	        java.util.function.Predicate<com.kycox.game.tools.Position> isHiddenCell) {
		var hiddenPointEaten = ladybug.isEatenAPoint() && !ladybug.isEatenAMegaPoint()
		        && isHiddenCell.test(ladybug.getPositionBlock());
		setScore(ghostsGroup, ladybug, hiddenPointEaten);
		setMessages(ghostsGroup, ladybug, groupMessages, hiddenPointEaten);
	}
}
