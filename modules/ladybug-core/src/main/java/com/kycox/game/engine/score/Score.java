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
package com.kycox.game.engine.score;

import com.kycox.game.tools.Position;
import java.util.function.Predicate;
import java.util.List;
import com.kycox.game.snapshot.MessageType;
import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.constant.fruits.Fruits;
import lombok.Getter;
import lombok.Setter;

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

	private void setLadybugMessages(Ladybug ladybug, GroupMessages groupMessages, boolean hiddenPointEaten) {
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
	}

	private void setLadybugScore(Ladybug ladybug, boolean hiddenPointEaten) {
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
	}

	/** Les fantômes mangés comptent une fois pour l'équipe, quel que soit le nombre de Ladybug. */
	private void setEatenGhostsScoreAndMessages(GhostsGroup ghostsGroup, GroupMessages groupMessages) {
		addScore(ghostsGroup.getNbrEatenGhosts() * GameMainConstants.SCORE_EATEN_GHOST);
		ghostsGroup.getGhosts().stream().filter(g -> g.getGhostActions().isEatenByLadybug())
		        .forEach(g -> groupMessages.add(g.getPosition(), Integer.toString(GameMainConstants.SCORE_EATEN_GHOST),
		                MessageType.POINT));
	}

	/**
	 * Adjust the score number
	 */
	public void setScoreAndMessages(GhostsGroup ghostsGroup, List<Ladybug> ladybugs, GroupMessages groupMessages) {
		setScoreAndMessages(ghostsGroup, ladybugs, groupMessages, cell -> false);
	}

	/**
	 * Comme ci-dessus, mais une gomme simple mangée dans une zone cachée (chemins cachés)
	 * est un bonus : {@link GameMainConstants#SCORE_HIDDEN_POINT} points au lieu d'un, avec
	 * son message.
	 *
	 * @param isHiddenCell dit si une case est dans une zone cachée
	 */
	public void setScoreAndMessages(GhostsGroup ghostsGroup, List<Ladybug> ladybugs, GroupMessages groupMessages,
	        Predicate<Position> isHiddenCell) {
		ladybugs.forEach(ladybug -> {
			var hiddenPointEaten = ladybug.isEatenAPoint() && !ladybug.isEatenAMegaPoint()
			        && isHiddenCell.test(ladybug.getPositionBlock());
			setLadybugScore(ladybug, hiddenPointEaten);
			setLadybugMessages(ladybug, groupMessages, hiddenPointEaten);
		});
		setEatenGhostsScoreAndMessages(ghostsGroup, groupMessages);
	}
}
