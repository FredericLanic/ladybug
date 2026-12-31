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
package com.kycox.game.libgdx;

import java.util.List;

import com.kycox.game.libgdx.scene.ControlsDrawing;
import com.kycox.game.libgdx.scene.DoorFace;
import com.kycox.game.libgdx.scene.Label;
import com.kycox.game.libgdx.scene.Picture;
import com.kycox.game.libgdx.scene.Scene;
import com.kycox.game.libgdx.scene.Segment;
import com.kycox.game.presentation.WallStroke;

/** Décide quoi dessiner, calque par calque ; le pinceau sait comment. */
final class ScenePainter {
	/** Les couches des murs « tube », du fond vers le devant, comme sur la page web. */
	private static final List<Tube> TUBE = List.of(new Tube(0x0a0a4d, 8, 0), new Tube(0x2121ff, 6, 0),
	        new Tube(0x6464ff, 3, 0), new Tube(0xd3d3ff, 1, 1));
	private static final int ARC_PIECES = 8;
	private static final int DOOR_COLOR = 0x852bff;
	/** Le trait du mur est large : on efface large et on pointille épais. */
	private static final float DOOR_ERASER = 10;
	private static final float DOOR_LINE = 4;
	private static final int BACKGROUND = 0x000000;

	private record Tube(int color, float width, float offset) {
	}

	private final Brush brush;

	ScenePainter(Brush brush) {
		this.brush = brush;
	}

	void paint(Scene scene) {
		scene.floor().forEach(this::paint);
		scene.doors().forEach(this::paint);
		scene.dots().forEach(dot -> brush.disc(dot.x(), dot.y(), dot.radius(), dot.color()));
		scene.pictures().forEach(this::paint);
		scene.labels().forEach(this::paint);
	}

	/** Les commandes au doigt, sous le jeu. */
	void paint(ControlsDrawing controls) {
		controls.strokes().forEach(stroke -> paint(stroke.segment(), stroke.width(), stroke.color(), 1));
		controls.labels().forEach(this::paint);
	}

	private void paint(Label label) {
		brush.text(label.text(), label.x(), label.y(), label.color());
	}

	/** Les murs, à part : ils vont dans l'image de fond, sous tout le reste. */
	void paintWalls(List<WallStroke> walls) {
		for (var tube : TUBE) {
			for (var wall : walls) {
				switch (wall) {
				case WallStroke.Line line -> wallPiece(tube, line.x1(), line.y1(), line.x2(), line.y2());
				case WallStroke.Arc arc -> paintArc(tube, arc);
				}
			}
		}
	}

	/** Un quart de cercle, en petits segments ; les angles sont ceux de Java2D. */
	private void paintArc(Tube tube, WallStroke.Arc arc) {
		var radius = arc.diameter() / 2f;
		var centreX = arc.x() + radius;
		var centreY = arc.y() + radius;
		for (var piece = 0; piece < ARC_PIECES; piece++) {
			var from = Math.toRadians(arc.startAngle() + (double) arc.sweepAngle() * piece / ARC_PIECES);
			var to = Math.toRadians(arc.startAngle() + (double) arc.sweepAngle() * (piece + 1) / ARC_PIECES);
			wallPiece(tube, centreX + radius * (float) Math.cos(from), centreY - radius * (float) Math.sin(from),
			        centreX + radius * (float) Math.cos(to), centreY - radius * (float) Math.sin(to));
		}
	}

	private void wallPiece(Tube tube, float x1, float y1, float x2, float y2) {
		brush.line(x1 - tube.offset(), y1 - tube.offset(), x2 - tube.offset(), y2 - tube.offset(), tube.width(),
		        tube.color(), 1);
	}

	private void paint(DoorFace door) {
		door.erase().ifPresent(segment -> paint(segment, DOOR_ERASER, BACKGROUND, 1));
		door.dashes().forEach(dash -> paint(dash, DOOR_LINE, DOOR_COLOR, door.alpha()));
	}

	private void paint(Segment segment, float width, int color, float alpha) {
		brush.line(segment.x1(), segment.y1(), segment.x2(), segment.y2(), width, color, alpha);
	}

	private void paint(Picture picture) {
		brush.image(picture.path(), picture.x(), picture.y(), picture.alpha());
	}
}
