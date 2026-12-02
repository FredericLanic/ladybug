package com.kycox.game.engine.view.map.rendering;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;

import com.kycox.game.engine.view.map.MazeOutline;
import com.kycox.game.engine.view.map.OutlineBlock;
import com.kycox.game.tools.Position;

/**
 * Un contour de labyrinthe de 15 × 15 cases pour les tests de rendu : toutes les
 * cases n'ont aucune bordure, puis le test pose les bordures qu'il veut avec
 * {@link #with(int, int, String)}.
 */
final class OutlineFixture {
	static final int SIZE = 15;

	private final Map<Position, OutlineBlock> blocks = new HashMap<>();
	private final MazeOutline outline = mock(MazeOutline.class);

	OutlineFixture() {
		for (var x = 0; x < SIZE; x++) {
			for (var y = 0; y < SIZE; y++) {
				set(x, y, "");
			}
		}
		when(outline.getNbrBlocksByLine()).thenReturn(SIZE);
		when(outline.getNbrLines()).thenReturn(SIZE);
		when(outline.getBlock(org.mockito.ArgumentMatchers.any())).thenAnswer(call -> blocks.get(call.<Position>getArgument(0)));
	}

	/**
	 * Pose les bordures d'une case.
	 *
	 * @param borders lettres des bordures présentes : {@code L} gauche, {@code U}
	 *                haut, {@code R} droite, {@code D} bas (ex. {@code "LU"})
	 */
	OutlineFixture with(int column, int row, String borders) {
		set(column, row, borders);
		return this;
	}

	MazeOutline outline() {
		return outline;
	}

	private void set(int column, int row, String borders) {
		var block = mock(OutlineBlock.class);
		when(block.getCoordinate()).thenReturn(new Position(column, row));
		when(block.isBorderLeft()).thenReturn(borders.contains("L"));
		when(block.isBorderUp()).thenReturn(borders.contains("U"));
		when(block.isBorderRight()).thenReturn(borders.contains("R"));
		when(block.isBorderDown()).thenReturn(borders.contains("D"));
		blocks.put(new Position(column, row), block);
	}
}
