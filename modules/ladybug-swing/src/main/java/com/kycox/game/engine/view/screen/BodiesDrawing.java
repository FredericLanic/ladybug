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
package com.kycox.game.engine.view.screen;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.image.ImageObserver;
import java.util.List;

import com.kycox.game.engine.view.ghost.GhostPalette;
import com.kycox.game.engine.view.ghost.GhostView;
import com.kycox.game.engine.view.ghost.GhostsBodyImages;
import com.kycox.game.engine.view.ladybug.LadybugCommun;
import com.kycox.game.engine.view.map.LampVeil;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Perception;
import com.kycox.game.tools.Utils;
import com.kycox.game.visibility.VisibilityRule;

/** Les personnages posés sur le labyrinthe : les fantômes (et leurs repères de mise au point) et Ladybug. */
public final class BodiesDrawing {
	private static final int HALF_BLOCK = GameMainConstants.BLOCK_SIZE / 2;
	/** Trait pointillé entre un fantôme et sa destination (mode debug). */
	private static final Stroke TARGET_LINE = new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0,
	        new float[] { 6, 6 }, 0);
	/** Opacité du petit fantôme posé sur la destination (mode debug). */
	private static final float TARGET_GHOST_OPACITY = 0.75f;

	private final GhostView ghostView;
	private final LampVeil lampVeil;
	private final LocalPreferences localPreferences;

	public BodiesDrawing(GhostView ghostView, LampVeil lampVeil, LocalPreferences localPreferences) {
		this.ghostView = ghostView;
		this.lampVeil = lampVeil;
		this.localPreferences = localPreferences;
	}

	/** Les fantômes visibles, puis, en mode debug, leurs cercles d'attaque et leurs cibles. */
	public void drawGhosts(Graphics2D g2d, ScreenFrame frame) {
		var snapshot = frame.snapshot();
		var ghosts = snapshot.ghosts();
		var visibility = VisibilityRule.of(snapshot, Perception.STANDARD);
		var hiddenCells = snapshot.maze().hiddenCells();
		ghosts.stream().filter(ghost -> visibility.isGhostVisible(ghost.position(), !ghost.computed()))
		        .filter(ghost -> !visibility.isInsideUnrevealedHiddenZone(ghost.position(), hiddenCells))
		        .forEach(ghost -> drawLitGhost(g2d, ghost, visibility, frame.observer()));

		if (localPreferences.isDebugMode()) {
			drawAttackCircles(g2d, ghosts);
			drawTargets(g2d, ghosts, frame.observer());
		}
	}

	public void drawLadybug(Graphics2D g2d, ScreenFrame frame, LadybugCommun ladybugView) {
		var ladybug = frame.snapshot().ladybug();
		var image = ladybugView.getImage(ladybug.viewDirection());
		g2d.drawImage(image, ladybug.position().x() + 1, ladybug.position().y() + 1, frame.observer());
	}

	/**
	 * Un fantôme éclairé comme le décor à sa position : en mode lampe il apparaît
	 * en fondu au bord du cercle de lumière, au lieu de surgir en pleine lumière
	 * dans le noir.
	 */
	private void drawLitGhost(Graphics2D g2d, GhostSnapshot ghost, VisibilityRule visibility, ImageObserver observer) {
		var light = visibility.isEverythingVisible() || !ghost.computed() ? 1.0
		        : lampVeil.lightAt(visibility.observers(), visibility.lightRadiusInPixels(), ghost.position());
		var previous = g2d.getComposite();
		if (light < 1.0) {
			g2d.setComposite(AlphaComposite.SrcOver.derive((float) light));
		}
		g2d.drawImage(ghostView.getImage(ghost), ghost.position().x() + 1, ghost.position().y() + 1, observer);
		g2d.setComposite(previous);
	}

	private void drawAttackCircles(Graphics2D g2d, List<GhostSnapshot> ghosts) {
		g2d.setColor(Color.RED);
		ghosts.stream().filter(ghost -> ghost.maximumAttackDist() > 0).forEach(ghost -> {
			var radius = ghost.maximumAttackDist();
			g2d.drawOval(ghost.position().x() + 1 - radius + HALF_BLOCK, ghost.position().y() + 1 - radius + HALF_BLOCK,
			        radius * 2, radius * 2);
		});
	}

	/**
	 * Pour chaque fantôme qui vise une case, un trait pointillé de sa couleur
	 * jusqu'à cette case, et un petit fantôme de sa couleur posé dessus.
	 */
	void drawTargets(Graphics2D g2d, List<GhostSnapshot> ghosts, ImageObserver observer) {
		var previousStroke = g2d.getStroke();
		var previousComposite = g2d.getComposite();
		var miniSize = HALF_BLOCK;
		for (var ghost : ghosts) {
			ghost.targetBlock().ifPresent(block -> {
				var target = Utils.convertBlockPointToGraphicPoint(block);
				var targetX = target.x() + HALF_BLOCK;
				var targetY = target.y() + HALF_BLOCK;
				g2d.setComposite(previousComposite);
				g2d.setColor(GhostPalette.of(ghost.color()));
				g2d.setStroke(TARGET_LINE);
				g2d.drawLine(ghost.position().x() + 1 + HALF_BLOCK, ghost.position().y() + 1 + HALF_BLOCK, targetX,
				        targetY);
				g2d.setComposite(AlphaComposite.SrcOver.derive(TARGET_GHOST_OPACITY));
				g2d.drawImage(GhostsBodyImages.of(ghost.color()).getImage(), targetX - miniSize / 2,
				        targetY - miniSize / 2, miniSize, miniSize, observer);
			});
		}
		g2d.setStroke(previousStroke);
		g2d.setComposite(previousComposite);
	}
}
