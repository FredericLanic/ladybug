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
package com.kycox.game.visibility;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.tools.Perception;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;

/**
 * Règle de visibilité (étape 6.4) : pour des observateurs donnés, qu'est-ce qui
 * est visible ? Elle sort de {@code CentralView} (module {@code ladybug-swing}) les distances écrites en dur, et
 * se teste sans écran.
 * <p>
 * Les observateurs sont les Ladybug en vie et les fantômes joués par un humain. En écran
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

	/**
	 * Règle d'un battement : observateurs = les Ladybug en vie et les fantômes humains. Le
	 * voile du mode lampe est posé pendant la partie et dès l'écran « Niveau I »
	 * ; ailleurs (présentation, fin de niveau...), tout est visible.
	 */
	public static VisibilityRule of(GameSnapshot snapshot, Perception perception) {
		var given = snapshot.viewpoint().lamps();
		var observers = given.isEmpty() ? observersIn(snapshot) : given;
		var veiled = snapshot.isInGame() || snapshot.is(GameStatus.LEVEL_STARTING);
		return new VisibilityRule(!veiled || !snapshot.litLampMode(), observers, perception);
	}

	private static List<Position> observersIn(GameSnapshot snapshot) {
		var observers = new ArrayList<Position>();
		lampBearers(snapshot).forEach(ladybug -> observers.add(ladybug.position()));
		snapshot.ghosts().stream().filter(ghost -> !ghost.computed()).forEach(ghost -> observers.add(ghost.position()));
		return observers;
	}

	/**
	 * Les Ladybug qui éclairent : ceux qui ne sont pas morts, agonie comprise. S'ils le sont
	 * tous (fin de partie), le premier garde sa lampe.
	 */
	private static List<LadybugSnapshot> lampBearers(GameSnapshot snapshot) {
		var alive = snapshot.ladybugs().stream().filter(ladybug -> ladybug.status() != LadybugStatus.DEAD).toList();
		return alive.isEmpty() ? snapshot.ladybugs().stream().limit(1).toList() : alive;
	}

	/** Tout est-il visible (hors partie ou sans mode lampe) ? Alors aucune case n'est masquée. */
	public boolean isEverythingVisible() {
		return everythingVisible;
	}

	/** Positions (en pixels) des observateurs : les Ladybug et les fantômes humains. */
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
	 * Rayon du cercle de vision d'un personnage dans une zone cachée, en pixels :
	 * {@code hiddenZoneRadius} cases, plus une demi-case pour partir du centre du personnage.
	 */
	public double hiddenZoneVisionRadiusInPixels() {
		return (perception.hiddenZoneRadius() + 0.5) * GameMainConstants.BLOCK_SIZE;
	}

	/**
	 * Les centres (en pixels) des observateurs qui sont dans une zone cachée, ou dans la case qui y
	 * donne accès (la porte, par exemple) : chacun voit, autour de lui, un cercle de la zone. Il suit
	 * le personnage pixel par pixel.
	 */
	public List<Position> hiddenZoneObserverCentres(Set<Position> hiddenCells) {
		var half = GameMainConstants.BLOCK_SIZE / 2;
		return observers.stream().filter(observer -> isInOrBesideHiddenZone(blockOfCentre(observer), hiddenCells))
		        .map(observer -> new Position(observer.x() + half, observer.y() + half)).toList();
	}

	/** La case est dans la zone cachée, ou touche la zone (côté à côté) : c'est son entrée. */
	private static boolean isInOrBesideHiddenZone(Position cell, Set<Position> hiddenCells) {
		return hiddenCells.contains(cell) || hiddenCells.contains(cell.translate(-1, 0))
		        || hiddenCells.contains(cell.translate(1, 0)) || hiddenCells.contains(cell.translate(0, -1))
		        || hiddenCells.contains(cell.translate(0, 1));
	}

	/**
	 * Une case d'une zone cachée se voit-elle ? Seulement si son centre est dans le cercle de vision
	 * d'un observateur qui est lui-même dans la zone. Vue de l'extérieur, la zone ne montre rien,
	 * même sans mode lampe. L'écran étant commun, ce que voit un observateur est vu de tous.
	 *
	 * @param cell        la case à tester (une case de la zone)
	 * @param hiddenCells toutes les cases des zones cachées
	 */
	public boolean isHiddenCellRevealed(Position cell, Set<Position> hiddenCells) {
		var radius = hiddenZoneVisionRadiusInPixels();
		var half = GameMainConstants.BLOCK_SIZE / 2;
		var cellPixels = Utils.convertBlockPointToGraphicPoint(cell);
		var cellCentre = new Position(cellPixels.x() + half, cellPixels.y() + half);
		return hiddenZoneObserverCentres(hiddenCells).stream().anyMatch(centre -> centre.distance(cellCentre) <= radius);
	}

	/**
	 * Les cases cachées qu'un observateur de la zone révèle : leur ensemble, vide si personne
	 * n'est dans une zone cachée.
	 */
	public Set<Position> revealedHiddenCells(Set<Position> hiddenCells) {
		if (hiddenCells.isEmpty()) {
			return Set.of();
		}
		var revealed = new HashSet<Position>();
		for (var cell : hiddenCells) {
			if (isHiddenCellRevealed(cell, hiddenCells)) {
				revealed.add(cell);
			}
		}
		return revealed;
	}

	/** Ce fantôme est-il dans une zone cachée que personne ne révèle ? Alors on ne le dessine pas. */
	public boolean isInsideUnrevealedHiddenZone(Position ghostPosition, Set<Position> hiddenCells) {
		var cell = blockOfCentre(ghostPosition);
		return hiddenCells.contains(cell) && !isHiddenCellRevealed(cell, hiddenCells);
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
