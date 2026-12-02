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

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.tools.Perception;
import com.kycox.game.tools.Position;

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

	/** La case dont le coin haut gauche est à cette position (en pixels) est-elle dessinée ? */
	public boolean isBlockVisible(Position blockPosition) {
		return everythingVisible || isNearAnObserver(blockPosition, perception.lightRadius());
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
