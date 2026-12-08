package com.kycox.game.engine.view.fps;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.engine.view.VisibilityRule;
import com.kycox.game.engine.view.fps.FpsRenderer.Sprite;
import com.kycox.game.engine.view.ghost.GhostPalette;
import com.kycox.game.snapshot.GameSnapshot;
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
	private static final double GHOST_RADIUS = 0.3;
	private static final double GHOST_LIFT = 0.1;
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
		for (var ghost : snapshot.ghosts()) {
			if (ghost.dying() || ghost.status() == GhostStatus.DYING
			        || !visibility.isGhostVisible(ghost.position(), !ghost.computed())
			        || visibility.isInsideUnrevealedHiddenZone(ghost.position(), hiddenCells)) {
				continue;
			}
			var scared = ghost.status() == GhostStatus.SCARED || ghost.status() == GhostStatus.FLASH;
			sprites.add(new Sprite((double) ghost.position().x() / block + 0.5, (double) ghost.position().y() / block + 0.5,
			        GHOST_RADIUS, GHOST_LIFT, scared ? SCARED_COLOR : GhostPalette.of(ghost.color())));
		}
		return sprites;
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
