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

import java.util.List;

import lombok.Getter;

import com.kycox.game.input.PlayerInput;
import com.kycox.game.maze.Maze;
import com.kycox.game.maze.ScreenBlock;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;


public abstract class UserBody extends Body {
	/**
	 * Les ordres du joueur qui pilote ce personnage (étape 5.1) : la dernière
	 * direction demandée au clavier, à la manette ou, plus tard, par le réseau.
	 */
	@Getter
	protected final PlayerInput playerInput = new PlayerInput(this::getName);

	/** La dernière direction demandée par le joueur. */
	protected Position userRequest() {
		return playerInput.requested();
	}

	/** Vrai si aucun mur de cette case ne barre la direction. */
	protected boolean canMove(Position direction, ScreenBlock screenBlock) {
		return ((!direction.equals(GameMainConstants.POINT_LEFT) || !screenBlock.isBorderLeft())
		        && (!direction.equals(GameMainConstants.POINT_RIGHT) || !screenBlock.isBorderRight())
		        && (!direction.equals(GameMainConstants.POINT_UP) || !screenBlock.isBorderUp())
		        && (!direction.equals(GameMainConstants.POINT_DOWN) || !screenBlock.isBorderDown()));
	}

	/** Comme {@link #move(ScreenBlock, Position)}, avec la dernière direction demandée par le joueur. */
	protected void move(ScreenBlock screenBlock) {
		move(screenBlock, userRequest());
	}

	/**
	 * Avance d'une case en suivant cette direction demandée, si le mur le permet ;
	 * sinon, garde sa direction ou s'arrête contre le mur.
	 */
	protected void move(ScreenBlock screenBlock, Position request) {
		if (isPerfectOnABlock()) {
			var hasRequest = request.x() != 0 || request.y() != 0;
			if (hasRequest && canMove(request, screenBlock)) {
				setDirection(request);
			}
			// Quand le body est coincé : au début ou quand il butte sur un mur.
			if (!canMove(getDirection(), screenBlock)) {
				setDirection(GameMainConstants.POINT_ZERO);
			}
		}
	}

	/** Avance d'un pas, à sa vitesse, dans sa direction. */
	protected void moveOneStep() {
		setPosition(getPosition().translate(getDirection().x() * getSpeed(), getDirection().y() * getSpeed()));
	}

	/**
	 * Téléporte le personnage sur la case d'arrivée, puis le fait repartir d'un pas
	 * dans sa direction, seulement si ce pas mène à une case du labyrinthe.
	 *
	 * <p>Dette D32 (22/11/2026) : avec un demi-tour demandé pile au centre du
	 * téléporteur, la direction pouvait pointer vers l'extérieur depuis la case
	 * d'arrivée (téléporteurs de coin) : le personnage sortait du labyrinthe et
	 * n'y revenait plus.
	 *
	 * <p>Si le pas vers l'extérieur est impossible, le personnage tourne (de côté, sinon
	 * demi-tour) pour entrer dans le labyrinthe ; il ne reste sur la case d'arrivée
	 * que si aucune direction n'entre dans le labyrinthe. Rester sur place ne suffisait pas : avec des demi-tours
	 * alternés (le bot de la démo, 22/11/2026), il repartait aussitôt par le même
	 * téléporteur, en ping-pong sans fin entre les deux bouts d'un tunnel.
	 */
	public void teleport(Maze maze) {
		if (isPerfectOnABlock()) {
			var currentScreenBlock = maze.getScreenBlock(getPositionBlock());
			var arrival = currentScreenBlock.getDestinationPoint();
			setPosition(Utils.convertBlockPointToGraphicPoint(arrival));
			if (!entersTheMaze(maze, arrival, getDirection())) {
				var exit = exitDirection(maze, arrival, getDirection());
				if (exit == null) {
					return;
				}
				setDirection(exit);
			}
			moveOneStep();
		}
	}

	/**
	 * La direction à prendre quand la direction actuelle ne mène pas dans le
	 * labyrinthe depuis la case d'arrivée : d'abord un virage (de côté), puis, en
	 * dernier recours, le demi-tour.
	 *
	 * <p>Le virage passe avant le demi-tour pour les téléporteurs de coin : avec
	 * le demi-tour, une touche maintenue dans le sens de la descente renvoyait
	 * aussitôt le personnage sur le téléporteur, en boucle sans fin (niveau 9 du 02/12/2026).
	 *
	 * @return la direction de sortie, ou {@code null} si aucune ne mène dans le labyrinthe
	 */
	private static Position exitDirection(Maze maze, Position arrival, Position direction) {
		var sideways = direction.x() == 0
		        ? List.of(GameMainConstants.POINT_RIGHT, GameMainConstants.POINT_LEFT)
		        : List.of(GameMainConstants.POINT_UP, GameMainConstants.POINT_DOWN);
		for (var turn : sideways) {
			if (entersTheMaze(maze, arrival, turn)) {
				return turn;
			}
		}
		var backwards = new Position(-direction.x(), -direction.y());
		return entersTheMaze(maze, arrival, backwards) ? backwards : null;
	}

	/** Vrai si un pas dans cette direction mène à une case accessible du labyrinthe. */
	private static boolean entersTheMaze(Maze maze, Position from, Position direction) {
		var next = maze.getScreenBlock(from.translate(direction.x(), direction.y()));
		return next != null && !next.isNotAccessible();
	}

	public String getName() {
		var className = getClass().toString();
		return className.substring(className.lastIndexOf(".") + 1);
	}
}
