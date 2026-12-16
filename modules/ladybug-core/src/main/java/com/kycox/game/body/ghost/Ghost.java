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
package com.kycox.game.body.ghost;

import com.kycox.game.tools.Position;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.UserBody;
import com.kycox.game.body.action.ghost.GhostActions;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.constant.ghost.GhostBehaviour;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.maze.Maze;
import com.kycox.game.maze.ScreenBlock;
import com.kycox.game.tools.maths.GhostSensitiveBehaviour;
import com.kycox.game.tools.Utils;
import com.kycox.game.maze.path.DistanceMap;
import lombok.Getter;
import lombok.Setter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Un fantôme. Classe concrète depuis l'étape 6.5 : ce qui distinguait Krok,
 * Fizz, Blub et Zorg (nom, couleur, comportement, vitesse) se règle dans le XML.
 */
public class Ghost extends UserBody {
	private static final Logger logger = LoggerFactory.getLogger(Ghost.class);
	@Getter
	private GhostBehaviour behaviour;
	/** Façon de choisir où aller ; déduite de {@link #behaviour} (raccourci XML). */
	private GhostMoveStrategy moveStrategy = new WanderStrategy();
	@Getter
	@Setter
	private GhostColor color;
	/** Nom affiché (Krok, Fizz…), réglé dans le XML. */
	@Setter
	private String name;
	/**
	 * Joué par l'ordinateur (vrai) ou par le deuxième joueur (faux). Porté par le
	 * fantôme depuis l'étape 4.2 ; avant, il vivait dans l'énumération des images,
	 * partagée par tout le programme.
	 */
	@Getter
	@Setter
	private boolean computed = true;
	/**
	 * Vrai quand l'ordinateur a repris ce fantôme à son joueur faute de vie : il le
	 * lui rend s'il regagne une vie. Faux pour un fantôme qui n'a jamais eu de
	 * joueur, ou dont le joueur est parti.
	 */
	@Getter
	@Setter
	private boolean takenOver = false;

	/**
	 * Actions du dernier battement. Jamais nulles depuis l'étape 4.2 (D23) : avant,
	 * elles n'existaient qu'après le premier battement de l'écran de présentation,
	 * et une touche pressée plus tôt faisait planter le jeu.
	 */
	@Getter
	private GhostActions ghostActions = new GhostActions();
	@Setter
	@Getter
	private GhostSensitiveBehaviour sensitiveBehaviour;
	/** Réglage de la vitesse (étape 6.2), choisi dans le XML. */
	@Setter
	private GhostSpeedPolicy speedPolicy;
	@Getter
	@Setter
	private GhostStatus status = GhostStatus.NORMAL;

	@Getter
	@Setter
	private int maximumAttackDist;

	@Getter
	private MoveStyle moveStyle = MoveStyle.MOVE_DEFAULT;

	/**
	 * Case visée pendant ce battement : celle de Ladybug (attaque), celle devant
	 * elle (comportement malin) ou le point de résurrection (fantôme mangé).
	 * {@code null} quand le fantôme fuit, va au hasard ou est joué par un humain.
	 * Ne sert qu'à l'affichage du mode debug : le déplacement ne la lit pas.
	 */
	@Getter
	private Position target;

	@Setter
	private boolean camouflage;

	/**
	 * Vrai si le fantôme de l'ordinateur peut faire demi-tour entre deux cases :
	 * seulement dans une partie à plusieurs Ladybug, le solo restant comme avant.
	 */
	@Setter
	private boolean turningBackBetweenCells;

	/** Vrai quand le fantôme a déjà fait demi-tour depuis la dernière case : un seul demi-tour entre deux cases. */
	private boolean turnedBackBetweenCells;

	// used only for debug view
	public enum MoveStyle {
		MOVE_TO, MOVE_SCARED, MOVE_DEFAULT, MOVE_REGENERATING
	}

	// FIXME : c'est une fonction un peu alambiquée en fait; un refacto me semble
	// nécessaire
	void defaultMoving(Maze maze) {
		List<Position> lstDirections = new ArrayList<>();
		if (isPerfectOnABlock()) {
			var currentScreenBlock = maze.getScreenBlock(getPositionBlock());
			if (!currentScreenBlock.isBorderLeft() && getDirection().x() != 1) {
				lstDirections.add(GameMainConstants.POINT_LEFT);
			}
			if (!currentScreenBlock.isBorderUp() && getDirection().y() != 1) {
				lstDirections.add(GameMainConstants.POINT_UP);
			}
			if (!currentScreenBlock.isBorderRight() && getDirection().x() != -1) {
				lstDirections.add(GameMainConstants.POINT_RIGHT);
			}
			if (!currentScreenBlock.isBorderDown() && getDirection().y() != -1) {
				lstDirections.add(GameMainConstants.POINT_DOWN);
			}
			// mise à jour de la direction
			if (lstDirections.isEmpty() && currentScreenBlock.isBlocked()) {
				setDirection(GameMainConstants.POINT_ZERO);
			} else if (lstDirections.isEmpty() && currentScreenBlock.isDeadEnd()) {
				setDirection(currentScreenBlock.getDirectionInDeadEnd());
			} else if (lstDirections.isEmpty()) {
				// NOTE : je ne sais pas si on arrive un jour ici
				logger.info("On ne devrait pas passer par ici");
				setDirection(new Position(getDirection().x(), -getDirection().y()));
			} else {
				setDirection(lstDirections.get(Utils.generateRandomInt(lstDirections.size())));
			}
			moveStyle = MoveStyle.MOVE_DEFAULT;
		}
		setPosition(getPosition().translate(getDirection().x() * getSpeed(), getDirection().y() * getSpeed()));
	}

	private boolean hasTouchedLadybug(Ladybug ladybug) {
		return isTooNearOfLadybug(ladybug) && isAllowedToDoActions() && ladybug.isAllowedToDoActions();
	}

	/** Effrayé, le fantôme est mangé ; sinon il attrape le Ladybug, sauf s'il est protégé. */
	private void meet(Ladybug ladybug) {
		if (isScaredOrFlashed()) {
			ghostActions.setEatenByLadybug(true);
		} else if (!ladybug.isProtected()) {
			ghostActions.setEatLadybug(true);
			ladybug.beCaught();
		}
	}

	@Override
	protected boolean isAllowedToDoActions() {
		return getStatus() != GhostStatus.DYING && getStatus() != GhostStatus.REGENERATED;
	}

	@Override
	public String getName() {
		return name != null ? name : super.getName();
	}

	public boolean isDying() {
		return getStatus() == GhostStatus.DYING;
	}

	public boolean isScaredOrFlashed() {
		return getStatus() == GhostStatus.SCARED || getStatus() == GhostStatus.FLASH;
	}

	public boolean isToBeTeleported() {
		return ghostActions.isToBeTeleported();
	}

	private boolean isTooNearOfLadybug(Ladybug ladybug) {
		return getPosition().distance(ladybug.getPosition()) < ((double) GameMainConstants.BLOCK_SIZE / 2);
	}

	public boolean isCamouflage() {
		return camouflage;
	}

	/**
	 * Les vies d'un fantôme comptent quand il appartient à un joueur, même repris par
	 * l'ordinateur en attendant de lui revenir.
	 */
	public boolean countsLives() {
		return !computed || takenOver;
	}

	/** Une vie de plus, sans plafond : ce fantôme vient d'attraper un Ladybug. */
	public void gainsALife() {
		setLeftLifes(getLeftLifes() + 1);
	}

	public void setBehaviour(GhostBehaviour behaviour) {
		this.behaviour = behaviour;
		this.moveStrategy = GhostMoveStrategy.of(behaviour);
	}

	public void moveComputedGhost(Ladybug ladybug, Maze maze) {
		// aucune destination tant qu'un déplacement ciblé ne la fixe pas
		target = null;
		if (isPerfectOnABlock()) {
			// pile sur une case : un nouveau demi-tour sera de nouveau possible
			turnedBackBetweenCells = false;
		}
		// Déplacement en fonction du status du fantôme
		switch (getStatus()) {
			case DYING -> regeneratePointMoving(maze);
			case FLASH, SCARED -> scaredOrFlashedMoving(ladybug.getPositionBlock(), maze);
			case NORMAL -> normalMoving(ladybug, maze);
			case REGENERATED -> { /* Do nothing */ }
			default -> logger.error("Le statut " + getStatus() + " n'est pas reconnu, le fantôme est immobile !!");
		}
	}

	/**
	 * Déplacement d'un fantôme joué par un humain, selon cette direction demandée
	 * (celle de sa boîte aux lettres en jeu, aucune pendant la présentation).
	 */
	public void moveGhostUser(Ladybug ladybug, Maze maze, Position ghostRequest) {
		target = null;

		switch (getStatus()) {
			case DYING -> moveComputedGhost(ladybug, maze);
			case REGENERATED -> { /* Do nothing */ }
			case FLASH, SCARED, NORMAL -> {
				move(maze.getScreenBlock(getPositionBlock()), ghostRequest);
				setPosition(getPosition().translate(getDirection().x() * getSpeed(), getDirection().y() * getSpeed()));
			}
			default -> logger.error("Le statut " + getStatus() + " n'est pas reconnu, le fantôme est immobile !!");
		}
	}

	private void moveScared(Position ladybugPosBlock, Maze maze) {
		var distances = DistanceMap.from(ladybugPosBlock, maze, false);
		if (!isPerfectOnABlock()) {
			// entre deux cases : demi-tour si Ladybug est plus proche devant que derrière
			turnBackBetweenCells(distances, true);
			setPosition(getPosition().translate(getDirection().x() * getSpeed(), getDirection().y() * getSpeed()));
			return;
		}
		var canScaredMove = false;
		var scaredDirection = GameMainConstants.POINT_ZERO;
		var towardLadybug = distances.directionTowardStart(getPositionBlock());
		if (!towardLadybug.equals(GameMainConstants.POINT_ZERO)) {
			scaredDirection = new Position(-towardLadybug.x(), -towardLadybug.y());
			canScaredMove = canMove(scaredDirection, maze.getScreenBlock(getPositionBlock()));
		}
		moveStyle = MoveStyle.MOVE_SCARED;
		if (canScaredMove) {
			setDirection(scaredDirection);
			setPosition(getPosition().translate(getDirection().x() * getSpeed(), getDirection().y() * getSpeed()));
		} else {
			defaultMoving(maze);
		}
	}

	void moveTo(Position ladybugPosBlock, Maze maze) {
		target = ladybugPosBlock;
		var distances = DistanceMap.from(ladybugPosBlock, maze, false);
		if (isPerfectOnABlock()) {
			if (!distances.isReachable(getPositionBlock())) {
				// Ladybug est hors d'atteinte (zone fermée par une porte) : le fantôme continue de se promener
				defaultMoving(maze);
				return;
			}
			// sur la case de Ladybug elle-même, la direction est nulle : le fantôme s'arrête
			setDirection(distances.directionTowardStart(getPositionBlock()));
			moveStyle = MoveStyle.MOVE_TO;
		} else {
			// entre deux cases : demi-tour si Ladybug est plus proche derrière que devant
			turnBackBetweenCells(distances, false);
		}
		setPosition(getPosition().translate(getDirection().x() * getSpeed(), getDirection().y() * getSpeed()));
	}

	/**
	 * Entre deux cases, fait demi-tour si la cible est plus proche de la case qu'on
	 * vient de quitter que de celle vers laquelle on va (ou, pour fuir, plus
	 * proche devant que derrière). Un seul demi-tour entre deux cases : pas
	 * d'allers-retours.
	 *
	 * @param distances les distances depuis la cible
	 * @param fleeing   vrai pour fuir la cible, faux pour la chercher
	 */
	private void turnBackBetweenCells(DistanceMap distances, boolean fleeing) {
		var direction = getDirection();
		if (!turningBackBetweenCells || turnedBackBetweenCells || direction.equals(GameMainConstants.POINT_ZERO)) {
			return;
		}
		var behind = Utils.convertGraphicPointToBlockPoint(getPosition());
		var ahead = behind;
		if (direction.x() > 0 || direction.y() > 0) {
			ahead = behind.translate(direction.x(), direction.y());
		} else {
			// la case lue est celle vers laquelle on va, car la position arrondit vers le haut-gauche
			behind = behind.translate(-direction.x(), -direction.y());
		}
		var distanceBehind = distances.distanceTo(behind);
		var distanceAhead = distances.distanceTo(ahead);
		if (distanceBehind == DistanceMap.UNREACHABLE || distanceAhead == DistanceMap.UNREACHABLE) {
			return;
		}
		if (fleeing ? distanceAhead < distanceBehind : distanceBehind < distanceAhead) {
			setDirection(new Position(-direction.x(), -direction.y()));
			turnedBackBetweenCells = true;
		}
	}

	/**
	 * Un fantôme normal poursuit un Ladybug en jeu, sauf s'il clignote (protégé après
	 * une vie perdue) : il le laisse alors fuir et se promène.
	 */
	private void normalMoving(Ladybug ladybug, Maze maze) {
		var chased = ladybug.isAllowedToDoActions() && !ladybug.isProtected();
		if (chased && getPosition().distance(ladybug.getPosition()) < getMaximumAttackDist()) {
			moveTo(ladybug.getPositionBlock(), maze);
		} else if (sensitiveBehaviour.isActive() && chased) {
			moveStrategy.move(this, ladybug, maze);
		} else {
			defaultMoving(maze);
		}
	}

	/**
	 * Direction à suivre depuis ce bloc sans heurter un mur : la direction actuelle
	 * si elle est libre, sinon la première libre qui ne fait pas demi-tour, sinon
	 * le demi-tour.
	 */
	private Position openDirectionFrom(ScreenBlock block) {
		var current = getDirection();
		if (!current.equals(GameMainConstants.POINT_ZERO) && canMove(current, block)) {
			return current;
		}
		var reverse = new Position(-current.x(), -current.y());
		return java.util.stream.Stream
		        .of(GameMainConstants.POINT_LEFT, GameMainConstants.POINT_UP, GameMainConstants.POINT_RIGHT,
		                GameMainConstants.POINT_DOWN)
		        .filter(d -> !d.equals(reverse) && canMove(d, block)).findFirst().orElse(reverse);
	}

	private void regeneratePointMoving(Maze maze) {
		target = Utils.convertGraphicPointToBlockPoint(maze.getRevivorGhostPos());
		// Le fantôme est arrivé au limite du block
		if (isPerfectOnABlock()) {
			// distances jusqu'au point de régénération
			var distances = DistanceMap.from(target, maze, false);
			if (!distances.isReachable(getPositionBlock())) {
				// aucun chemin vers le point de régénération : le fantôme continue de se promener
				defaultMoving(maze);
				return;
			}
			// À distance nulle, le fantôme est arrivé
			if (distances.distanceTo(getPositionBlock()) == 0) {
				// Le fantôme est arrivé au point de regénération, il redevient "normal" avec
				// une vitesse "normale" aussi
				setStatus(GhostStatus.AUTOGENERATED);
				// Il continue de bouger, mais jamais vers un mur : l'ancienne direction pouvait
				// le mener dans un mur (bug du niveau généré 16)
				setDirection(openDirectionFrom(maze.getScreenBlock(getPositionBlock())));
			} else {
				// prochain pas vers le point de régénération
				var next = distances.directionTowardStart(getPositionBlock());
				if (!next.equals(GameMainConstants.POINT_ZERO)) {
					setDirection(next);
				}
			}
			moveStyle = MoveStyle.MOVE_REGENERATING;
		}
		setPosition(getPosition().translate(getDirection().x() * getSpeed(), getDirection().y() * getSpeed()));
	}

	private void scaredOrFlashedMoving(Position ladybugPosBlock, Maze maze) {
		if (Utils.convertBlockPointToGraphicPoint(ladybugPosBlock).distance(getPosition()) < 5 * GameMainConstants.BLOCK_SIZE) {
			moveScared(ladybugPosBlock, maze);
		} else {
			defaultMoving(maze);
		}
	}

	/**
	 * Retourne les actions détectées issu du fantôme.
	 *
	 * */
	public void setGhostActions(List<Ladybug> ladybugs, Maze maze) {
		ghostActions = new GhostActions();
		ghostActions.setPosition(getPosition());
		// Détection des collisions entre ce fantôme et les Ladybug
		ladybugs.stream().filter(this::hasTouchedLadybug).forEach(this::meet);
		// calcule uniquement lorsque ladybug rempli le block
		if (isPerfectOnABlock()) {
			var currentScreenBlock = maze.getScreenBlock(getPositionBlock());
			ghostActions.setToBeTeleported(currentScreenBlock.isTeleportation());
		}
	}

	public void setInitSpeed(int numLevel) {
		initSpeedIndex(speedPolicy.startIndex(getSpeedFunction(), numLevel));
	}

	public void setNumLevel(int numLevel) {
		// initialise le comportement du fantôme en fonction du niveau
		getSensitiveBehaviour().setNumLevel(numLevel);
	}

	public void setSettingAfterBeEaten(int numLevel) {
		setPosition(Utils.convertBlockPointToGraphicPoint(getPositionBlock()));
		setStatus(GhostStatus.DYING);
		setSpeedIndex(getSpeedFunction().getRealIndexSpeedPlus(numLevel));
	}

	public void setSpeed(int numLevel, int perCent) {
		// la vitesse ne change qu'une fois le fantôme exactement sur une case
		if (!isPerfectOnABlock()) {
			return;
		}
		setSpeedIndex(speedPolicy.currentIndex(numLevel, getStartSpeedIndex(), getStatus() == GhostStatus.SCARED, isComputed(), perCent));
	}
}