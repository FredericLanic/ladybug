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
package com.kycox.game.engine.view.map.rendering;

import com.kycox.game.engine.view.map.MazeTheme;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.util.Arrays;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.engine.model.GameSnapshotFactory;
import com.kycox.game.testutil.GoldenMaster;
import com.kycox.game.testutil.LevelFixtures;
import com.kycox.game.presentation.MazeOutline;

/**
 * Filet de sécurité de l'étape 7D : tous les traits (lignes et arcs) que
 * {@link LinesRendering} dessine, case par case, sur les 8 niveaux, comparés à
 * une « photo » prise avant le remplacement des conditions par une table
 * (autotiling).
 *
 * <p>Un faux {@link Graphics2D} (Mockito) note chaque appel : l'ordre des
 * traits compte aussi, car il pourrait changer le rendu là où ils se
 * recouvrent. Pour régénérer la photo : {@code mvn test
 * -Dtest=LinesRenderingGoldenTest -Dgolden.update=true}.</p>
 */
class LinesRenderingGoldenTest {

	@Test
	@DisplayName("Les traits des 8 niveaux sont identiques à la photo de référence")
	void strokesMatchGolden() {
		GoldenMaster.assertMatches("lines-rendering", snapshot());
	}

	/** Une ligne par appel de dessin, précédée du niveau et de la case. */
	private String snapshot() {
		var report = new StringBuilder();
		var rendering = new LinesRendering(MazeTheme.defaults());
		IntStream.rangeClosed(1, 8).forEach(n -> {
			var maze = LevelFixtures.mazeOf(LevelFixtures.level(n));
			var outline = new MazeOutline().of(GameSnapshotFactory.mazeOf(maze));
			report.append("niveau ").append(n).append('\n');
			for (var y = 0; y < outline.getNbrLines(); y++) {
				for (var x = 0; x < outline.getNbrBlocksByLine(); x++) {
					var g2d = mock(Graphics2D.class);
					rendering.displayScreenBlockBorders(g2d, outline, x * GameMainConstants.BLOCK_SIZE,
					        y * GameMainConstants.BLOCK_SIZE);
					for (var call : mockingDetails(g2d).getInvocations()) {
						report.append(x).append(',').append(y).append(' ').append(call.getMethod().getName())
						        .append(describe(call.getArguments())).append('\n');
					}
				}
			}
		});
		return report.toString();
	}

	/** Les arguments d'un appel ; un trait est décrit par son épaisseur (son {@code toString} change à chaque exécution). */
	private String describe(Object[] arguments) {
		if (arguments.length == 1 && arguments[0] instanceof BasicStroke stroke) {
			return "[largeur " + stroke.getLineWidth() + "]";
		}
		return Arrays.toString(arguments);
	}
}
