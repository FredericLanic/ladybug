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
package com.kycox.game.engine.view.fps;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.visibility.VisibilityRule;
import com.kycox.game.engine.view.fps.FpsRenderer.Kind;
import com.kycox.game.engine.view.fps.FpsRenderer.Sprite;
import com.kycox.game.engine.view.ghost.GhostPalette;
import com.kycox.game.snapshot.FollowedCharacter;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * Transforme la photo de la partie en objets à dessiner à la première personne (prototype FPS) :
 * les gommes encore sur le sol et les fantômes.
 * <p>
 * Les mêmes règles que la vue du dessus s'appliquent, via {@link VisibilityRule} : en mode lampe,
 * seuls les objets proches sont montrés, et les zones cachées ne se dévoilent pas.
 */
public final class FpsSprites {
	private static final double POINT_RADIUS = 0.07;
	private static final double MEGA_POINT_RADIUS = 0.18;
	/** Les gommes sont posées par terre : leur centre est bien sous le niveau des yeux. */
	private static final double POINT_LIFT = 0.38;
	private static final double MEGA_POINT_LIFT = 0.32;
	private static final double GHOST_RADIUS = 0.28;
	private static final double GHOST_LIFT = 0.2;
	private static final Color POINT_COLOR = new Color(255, 235, 170);
	private static final Color MEGA_POINT_COLOR = Color.WHITE;
	private static final Color SCARED_COLOR = new Color(60, 90, 255);

	private FpsSprites() {
	}

	/**
	 * Les gommes et les fantômes visibles de la partie.
	 *
	 * @param snapshot   photo de la partie
	 * @param visibility ce que Ladybug a le droit de voir (mode lampe, zones cachées)
	 */
	public static List<Sprite> of(GameSnapshot snapshot, VisibilityRule visibility) {
		var sprites = new ArrayList<Sprite>();
		var maze = snapshot.maze();
		var hiddenCells = maze.hiddenCells();
		var block = GameMainConstants.BLOCK_SIZE;
		for (var cell : maze.cells()) {
			if (!cell.point() && !cell.megaPoint()) {
				continue;
			}
			var pixels = new Position(cell.coordinate().x() * block, cell.coordinate().y() * block);
			if (isHidden(pixels, visibility, hiddenCells) || !isLit(pixels, visibility)) {
				continue;
			}
			var x = cell.coordinate().x() + 0.5;
			var y = cell.coordinate().y() + 0.5;
			sprites.add(cell.megaPoint() ? new Sprite(x, y, MEGA_POINT_RADIUS, MEGA_POINT_LIFT, MEGA_POINT_COLOR)
			        : new Sprite(x, y, POINT_RADIUS, POINT_LIFT, POINT_COLOR));
		}
		for (var ghost : visibleGhosts(snapshot, visibility)) {
			if (isTheCamera(ghost, snapshot)) {
				continue;
			}
			var scared = isScared(ghost);
			sprites.add(new Sprite((double) ghost.position().x() / block + 0.5, (double) ghost.position().y() / block + 0.5,
			        GHOST_RADIUS, GHOST_LIFT, scared ? SCARED_COLOR : GhostPalette.of(ghost.color()),
			        scared ? Kind.SCARED_GHOST : Kind.GHOST));
		}
		return sprites;
	}

	/**
	 * Les fantômes que Ladybug a le droit de voir : ni mangés, ni cachés par le mode lampe, ni dans
	 * une zone cachée fermée. Le plan en haut à droite s'en sert aussi.
	 */
	public static List<GhostSnapshot> visibleGhosts(GameSnapshot snapshot, VisibilityRule visibility) {
		var hiddenCells = snapshot.maze().hiddenCells();
		return snapshot.ghosts().stream()
		        .filter(ghost -> !ghost.dying() && ghost.status() != GhostStatus.DYING)
		        .filter(ghost -> visibility.isGhostVisible(ghost.position(), !ghost.computed()))
		        .filter(ghost -> !visibility.isInsideUnrevealedHiddenZone(ghost.position(), hiddenCells)).toList();
	}

	/** La caméra est dans le fantôme que joue ce poste : il ne se dessine pas devant ses propres yeux. */
	private static boolean isTheCamera(GhostSnapshot ghost, GameSnapshot snapshot) {
		return snapshot.followedCharacter().filter(FollowedCharacter::ghost)
		        .map(followed -> followed.name().equals(ghost.name())).orElse(false);
	}

	/** Un fantôme effrayé : il a peur de Ladybug, qui vient de manger une méga-gomme. */
	public static boolean isScared(GhostSnapshot ghost) {
		return ghost.status() == GhostStatus.SCARED || ghost.status() == GhostStatus.FLASH;
	}

	/** Une gomme dans une zone cachée non révélée reste invisible, comme dans la vue du dessus. */
	private static boolean isHidden(Position pixels, VisibilityRule visibility, java.util.Set<Position> hiddenCells) {
		return visibility.isInsideUnrevealedHiddenZone(pixels, hiddenCells);
	}

	/** En mode lampe, une gomme n'est vue que dans le cercle de lumière d'un observateur. */
	private static boolean isLit(Position pixels, VisibilityRule visibility) {
		return visibility.isEverythingVisible()
		        || visibility.observers().stream().anyMatch(o -> o.distance(pixels) <= visibility.lightRadiusInPixels());
	}
}
