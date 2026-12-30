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

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;

import java.awt.Graphics2D;
import java.awt.Image;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.kycox.game.engine.view.images.LevelImages492;
import com.kycox.game.engine.view.images.LevelImages584;
import com.kycox.game.engine.view.images.LevelImagesRedLines;
import com.kycox.game.engine.model.GameSnapshotFactory;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.testutil.GoldenMaster;
import com.kycox.game.testutil.LevelFixtures;
import com.kycox.game.presentation.MazeOutline;

/**
 * Filet de sécurité des trois rendus en tuiles ({@link TilesRendering492},
 * {@link TilesRendering584} et {@link TilesRenderingRedLines}) : l'image choisie
 * pour chaque case des 8 niveaux est comparée à une « photo » de référence. Les
 * quatre rendus doivent rester fonctionnels (7D, 7E) ; celui des traits fins a
 * son propre filet, {@link LinesRenderingGoldenTest}.
 *
 * <p>Un faux {@link Graphics2D} (Mockito) note chaque {@code drawImage}. Une image
 * est désignée par le nom de sa constante ({@code RIGHT_LEFT_UP_DOWN}, etc.).
 * Pour régénérer les photos : {@code mvn test -Dtest=TilesRenderingGoldenTest
 * -Dgolden.update=true}.</p>
 */
class TilesRenderingGoldenTest {

	static Stream<Arguments> renderings() {
		return Stream.of(
		        Arguments.of("tiles-rendering-492", new TilesRendering492(), namesOf(LevelImages492.values())),
		        Arguments.of("tiles-rendering-584", new TilesRendering584(), namesOf(LevelImages584.values())),
		        Arguments.of("tiles-rendering-redlines", new TilesRenderingRedLines(),
		                namesOf(LevelImagesRedLines.values())));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("renderings")
	@DisplayName("l'image choisie pour chaque case des 8 niveaux est identique à la photo de référence")
	void imagesMatchGolden(String name, Rendering rendering, Map<Image, String> imageNames) {
		GoldenMaster.assertMatches(name, snapshot(rendering, imageNames));
	}

	/** Les noms des constantes, retrouvés à partir de leur image (comparée par identité). */
	private static <E extends Enum<E>> Map<Image, String> namesOf(E[] constants) {
		var names = new IdentityHashMap<Image, String>();
		for (var constant : constants) {
			try {
				names.put((Image) constant.getClass().getMethod("getImage").invoke(constant), constant.name());
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		}
		return names;
	}

	/** Une ligne par {@code drawImage}, précédée du niveau et de la case. */
	private String snapshot(Rendering rendering, Map<Image, String> imageNames) {
		var report = new StringBuilder();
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
						var image = (Image) call.getArguments()[0];
						report.append(x).append(',').append(y).append(' ').append(call.getMethod().getName())
						        .append(' ').append(imageNames.getOrDefault(image, "IMAGE_INCONNUE")).append(' ')
						        .append(call.getArguments()[1]).append(',').append(call.getArguments()[2]).append('\n');
					}
				}
			}
		});
		return report.toString();
	}
}
