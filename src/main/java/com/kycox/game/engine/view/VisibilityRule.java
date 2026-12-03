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
package com.kycox.game.engine.view;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.tools.Perception;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;

/**
 * Règle de visibilité (étape 6.4) : pour des observateurs donnés, qu'est-ce qui
 * est visible ? Elle sort de {@link CentralView} les distances écrites en dur, et
 * se teste sans écran.
 * <p>
 * Les observateurs sont Ladybug et les fantômes joués par un humain. En écran
 * partagé, la vue unique montre l'union de ce que perçoivent tous les joueurs
 * locaux. Les murs ne bloquent pas la vue.
 */
public final class VisibilityRule {
	private final boolean everythingVisible;
	private final List<Position> observers;
	private final Perception perception;

	/**
	 * @param everythingVisible vrai hors partie ou sans mode lampe : tout se voit
	 * @param observers         positions (en pixels) des observateurs
	 * @param perception        ce que perçoit chaque observateur
	 */
	public VisibilityRule(boolean everythingVisible, List<Position> observers, Perception perception) {
		this.everythingVisible = everythingVisible;
		this.observers = List.copyOf(observers);
		this.perception = perception;
	}

	/** Règle d'un battement : observateurs = Ladybug et les fantômes humains. */
	public static VisibilityRule of(GameSnapshot snapshot, Perception perception) {
		var observers = new ArrayList<Position>();
		observers.add(snapshot.ladybug().position());
		snapshot.ghosts().stream().filter(ghost -> !ghost.computed()).forEach(ghost -> observers.add(ghost.position()));
		return new VisibilityRule(!snapshot.isInGame() || !snapshot.litLampMode(), observers, perception);
	}

	/** Tout est-il visible (hors partie ou sans mode lampe) ? Alors aucune case n'est masquée. */
	public boolean isEverythingVisible() {
		return everythingVisible;
	}

	/** Positions (en pixels) des observateurs : Ladybug et les fantômes humains. */
	public List<Position> observers() {
		return observers;
	}

	/**
	 * Rayon de lumière autour de chaque observateur, en pixels : {@code lightRadius}
	 * cases, plus une demi-case pour partir du centre du personnage et non de son
	 * coin haut gauche.
	 */
	public double lightRadiusInPixels() {
		return (perception.lightRadius() + 0.5) * GameMainConstants.BLOCK_SIZE;
	}

	/**
	 * Une case d'une zone cachée se voit-elle ? Seulement si un observateur est lui-même
	 * dans la zone et à {@code hiddenZoneRadius} cases ou moins. Vue de l'extérieur, la
	 * zone ne montre rien, même sans mode lampe. L'écran étant commun, ce que voit un
	 * observateur est vu de tous.
	 *
	 * @param cell        la case à tester (une case de la zone)
	 * @param hiddenCells toutes les cases des zones cachées
	 */
	public boolean isHiddenCellRevealed(Position cell, Set<Position> hiddenCells) {
		var radius = perception.hiddenZoneRadius() * GameMainConstants.BLOCK_SIZE;
		var cellPixels = Utils.convertBlockPointToGraphicPoint(cell);
		return observers.stream().anyMatch(observer -> hiddenCells.contains(blockOfCentre(observer))
		        && observer.distance(cellPixels) <= radius);
	}

	/** La case qui contient le centre du personnage (sa position est son coin haut gauche). */
	private static Position blockOfCentre(Position observer) {
		var half = GameMainConstants.BLOCK_SIZE / 2;
		return new Position((observer.x() + half) / GameMainConstants.BLOCK_SIZE,
		        (observer.y() + half) / GameMainConstants.BLOCK_SIZE);
	}

	/** Ce fantôme est-il dessiné ? Un fantôme humain l'est toujours. */
	public boolean isGhostVisible(Position ghostPosition, boolean humanGhost) {
		return everythingVisible || humanGhost || isNearAnObserver(ghostPosition, perception.detectRadius());
	}

	private boolean isNearAnObserver(Position position, double radiusInBlocks) {
		var radius = radiusInBlocks * GameMainConstants.BLOCK_SIZE;
		return observers.stream().anyMatch(observer -> observer.distance(position) <= radius);
	}
}
