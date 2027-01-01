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

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.libgdx.scene.DoorFace;
import com.kycox.game.libgdx.scene.Dot;
import com.kycox.game.libgdx.scene.Label;
import com.kycox.game.libgdx.scene.Picture;
import com.kycox.game.libgdx.scene.Scene;
import com.kycox.game.libgdx.scene.Segment;
import com.kycox.game.libgdx.scene.TextSize;
import com.kycox.game.presentation.WallStroke;

class ScenePainterTest {
	/** Note ce qu'on lui demande. */
	private static final class Recorder implements Brush {
		private final List<String> calls = new ArrayList<>();
		private final List<float[]> lines = new ArrayList<>();

		@Override
		public void line(float x1, float y1, float x2, float y2, float width, int color, float alpha) {
			calls.add("line " + Integer.toHexString(color) + " " + Math.round(width));
			lines.add(new float[] { x1, y1, x2, y2 });
		}

		@Override
		public void disc(float x, float y, float radius, int color) {
			calls.add("disc");
		}

		@Override
		public void image(String path, float x, float y, float alpha) {
			calls.add("image " + path);
		}

		@Override
		public void text(Label label) {
			calls.add("text " + label.text());
		}
	}

	private final Recorder brush = new Recorder();

	private void paint(List<DoorFace> doors) {
		new ScenePainter(brush).paint(new Scene(48, 48, List.of(), List.of(new Picture("floor", 0, 0, 1)), doors,
		        List.of(new Dot(1, 1, 2, 0)), List.of(new Picture("ghost", 0, 0, 1)),
		        List.of(new Label("score", 0, 0, new TextSize(21, 40), 0))));
	}

	private void paintWalls(WallStroke wall) {
		new ScenePainter(brush).paintWalls(List.of(wall));
	}

	@Test
	@DisplayName("les calques vont du fond vers le devant")
	void layersGoFromBackToFront() {
		var door = new DoorFace(Optional.of(new Segment(0, 0, 0, 48)), List.of(new Segment(0, 4, 0, 10)), 1);

		paint(List.of(door, new DoorFace(Optional.empty(), List.of(), 1)));

		assertThat(brush.calls).containsExactly("image floor", "line 0 10", "line 852bff 4", "disc", "image ghost",
		        "text score");
	}

	@Test
	@DisplayName("un mur droit est tracé en quatre couches")
	void aStraightWallHasFourLayers() {
		paintWalls(new WallStroke.Line(0, 0, 48, 0));

		assertThat(brush.calls).filteredOn(call -> call.startsWith("line")).containsExactly("line a0a4d 8",
		        "line 2121ff 6", "line 6464ff 3", "line d3d3ff 1");
	}

	@Test
	@DisplayName("un quart de cercle part de l'angle de Java2D : 90 degrés est en haut")
	void anArcStartsWhereJava2dSaysSo() {
		paintWalls(new WallStroke.Arc(0, 0, 48, 90, 90));

		var first = brush.lines.get(0);
		var last = brush.lines.get(7);
		assertThat(first[0]).isEqualTo(24);
		assertThat(first[1]).isZero();
		assertThat(last[2]).isZero();
		assertThat(last[3]).isEqualTo(24);
	}
}
