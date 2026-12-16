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
package com.kycox.game.body.ladybug;


import com.kycox.game.maze.ScreenBlock;
import java.util.Set;
import com.kycox.game.tools.Position;
import com.kycox.game.body.action.ladybug.LadybugActions;
import com.kycox.game.body.UserBody;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.maze.Maze;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

@Getter
public final class Ladybug extends UserBody {
	/**
	 * Actions du dernier battement. Jamais nulles depuis l'étape 4.2 (D23) : avant,
	 * elles n'existaient qu'après le premier battement de l'écran de présentation.
	 */
	private LadybugActions ladybugActions = new LadybugActions();
	@Setter
	private LadybugStatus status = LadybugStatus.NORMAL;
	private Position viewDirection = GameMainConstants.POINT_UP;
	/** La couleur de ce Ladybug, bleu tant qu'on n'en choisit pas une autre. */
	@Setter
	private LadybugColor color = LadybugColor.BLUE;
	/** Le nom qui distingue ce Ladybug : c'est aussi le personnage que choisit un joueur. */
	@Setter
	private String name = "Ladybug";
	/** Vrai quand l'ordinateur pilote ce Ladybug (un {@link LadybugPilot}), faux quand un joueur le dirige. */
	@Setter
	private boolean computed;
	/** L'agonie de ce Ladybug à plusieurs : chacun a la sienne. */
	@Getter(AccessLevel.NONE)
	private final LadybugDying agony = new LadybugDying();
	/** Battements restants pendant lesquels ce Ladybug ne peut pas être attrapé. */
	@Getter(AccessLevel.NONE)
	private int protectionBeats;

	public int getEatenAIdRefFruit() {
		return ladybugActions.getEatenAIdRefFruit();
	}

	public boolean hasEatenAFruit() {
		return getEatenAIdRefFruit() != GameMainConstants.NOFRUITID;
	}

	@Override
	public boolean isAllowedToDoActions() {
		return getStatus() != LadybugStatus.DYING && getStatus() != LadybugStatus.DEAD;
	}

	public boolean isEatenAMegaPoint() {
		return ladybugActions.isEatenAMegaPoint();
	}

	public boolean isEatenAPoint() {
		return ladybugActions.isEatenAPoint();
	}

	public boolean isToBeTeleported() {
		return ladybugActions.isToBeTeleported();
	}

	/**
	 * Ce Ladybug vient d'être attrapé : son agonie commence.
	 *
	 * @param agonyDuration la durée de l'agonie, en millisecondes
	 */
	public void startAgony(long agonyDuration) {
		setStatus(LadybugStatus.DYING);
		agony.setAgonyDuration(agonyDuration);
		agony.initBip();
	}

	/**
	 * Un battement de la vie de ce Ladybug à plusieurs : son agonie avance, ou sa
	 * protection diminue. À la fin de l'agonie, il perd une vie, puis revient à la
	 * case de départ, protégé, ou reste hors jeu s'il n'a plus de vie. La partie et
	 * les autres personnages ne sont pas touchés.
	 *
	 * @param numLevel      le niveau en cours
	 * @param startPosition la case de départ du niveau, en points à l'écran
	 * @param countsLife    faux pour un Ladybug de l'ordinateur, qui revient sans perdre de vie
	 */
	public void lifeBeat(int numLevel, Position startPosition, boolean countsLife) {
		if (getStatus() == LadybugStatus.DYING) {
			agony.inProgress();
			if (agony.isEnd()) {
				endOfAgony(numLevel, startPosition, countsLife);
			}
		} else if (protectionBeats > 0) {
			protectionBeats--;
		}
	}

	/**
	 * Une agonie en cours se termine tout de suite.
	 *
	 * @param countsLife vrai quand une vie est perdue ; sans plus de vie, ce Ladybug sort du jeu
	 */
	public void endAgony(boolean countsLife) {
		if (getStatus() != LadybugStatus.DYING) {
			return;
		}
		if (countsLife) {
			lostsALife();
		}
		if (getLeftLifes() <= 0) {
			setStatus(LadybugStatus.DEAD);
		}
	}

	private void endOfAgony(int numLevel, Position startPosition, boolean countsLife) {
		endAgony(countsLife);
		if (isEliminated()) {
			return;
		}
		settingsForNewLevel(numLevel, startPosition);
		protectionBeats = GameMainConstants.LADYBUG_PROTECTION_MS / GameMainConstants.PACE;
	}

	/** Vrai juste après un retour en jeu : les fantômes ne peuvent pas l'attraper. */
	public boolean isProtected() {
		return protectionBeats > 0;
	}

	/** Vrai quand ce Ladybug n'a plus de vie : il regarde la fin de la partie. */
	public boolean isEliminated() {
		return getStatus() == LadybugStatus.DEAD && getLeftLifes() <= 0;
	}

	public void move(Maze maze) {
		if (ladybugActions.isToBeTeleported()) {
			teleport(maze);
			return;
		}
		var currentScreenBlock = maze.getScreenBlock(getPositionBlock());
		if (isPerfectOnABlock()) {
			if (canMove(userRequest(), currentScreenBlock)) {
				viewDirection = userRequest();
			}
			move(currentScreenBlock);
		}
		setPosition(getPosition().translate(getDirection().x() * getSpeed(), getDirection().y() * getSpeed()));
	}

	public LadybugActions setActions(Maze maze) {
		ladybugActions = new LadybugActions();
		// mourant ou mort, il ne mange plus rien
		if (!isAllowedToDoActions()) {
			return ladybugActions;
		}
		// demi-tour accepté à tout moment, même en cours de case, dans les deux sens :
		// avant, (x, -y) n'inversait que le sens vertical (dette D31)
		if (userRequest().equals(new Position(-getDirection().x(), -getDirection().y()))) {
			setDirection(userRequest());
			viewDirection = getDirection();
		}
		// calcule uniquement lorsque ladybug rempli le block
		if (isPerfectOnABlock()) {
			var currentScreenBlock = maze.getScreenBlock(getPositionBlock());
			ladybugActions.setCurrentScreenBlock(currentScreenBlock);
			ladybugActions.setEatenAPoint(currentScreenBlock.isPoint());
			ladybugActions.setEatenAMegaPoint(currentScreenBlock.isMegaPoint());
			ladybugActions.setToBeTeleported(currentScreenBlock.isTeleportation());
			ladybugActions.setEatenAIdRefFruit(currentScreenBlock.getIdRefFruit());
		}
		return ladybugActions;
	}

	/**
	 * À plusieurs, une gomme ou un fruit n'est mangé qu'une fois : si un autre
	 * Ladybug a déjà pris la case à ce battement, celui-ci ne mange rien.
	 *
	 * @param claimed les cases déjà prises à ce battement, complétées ici
	 */
	public void claimFood(Set<ScreenBlock> claimed) {
		var block = ladybugActions.getCurrentScreenBlock();
		if (block != null && !claimed.add(block)) {
			ladybugActions.forgetFood();
		}
	}

	/** Un fantôme vient de l'attraper. */
	public void beCaught() {
		ladybugActions.setCaught(true);
	}

	/** Vrai si un fantôme l'a attrapé à ce battement. */
	public boolean isCaught() {
		return ladybugActions.isCaught();
	}

	public void settingsForNewLevel(int numLevel, Position startPosition) {
		setPosition(startPosition);
		setDirection(GameMainConstants.POINT_ZERO);
		viewDirection = GameMainConstants.POINT_ZERO;
		playerInput.reset();
		setStatus(LadybugStatus.NORMAL);
		protectionBeats = 0;
		initSpeedIndex(getSpeedFunction().getRealIndexSpeed(numLevel));
	}

	@Override
	public String toString() {
		var sb = new StringBuilder();
		sb.append("Ladybug ");
		sb.append("position: " + getPosition());
		return sb.toString();
	}
}
