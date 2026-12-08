package com.kycox.game.testutil;

import java.util.ArrayList;
import java.util.function.UnaryOperator;

import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.Position;

/**
 * Labyrinthes minuscules pour les tests : des pièces carrées dont on modifie les cases à la
 * demande.
 */
public final class Mazes {
	private Mazes() {
	}

	/**
	 * Une pièce vide de {@code size} × {@code size} cases, dont seuls les bords extérieurs sont des
	 * murs.
	 *
	 * @param size   côté de la pièce, en cases
	 * @param change modification appliquée à chaque case (par exemple pour y ajouter un mur)
	 */
	public static MazeSnapshot room(int size, UnaryOperator<CellSnapshot> change) {
		var cells = new ArrayList<CellSnapshot>();
		for (var y = 0; y < size; y++) {
			for (var x = 0; x < size; x++) {
				var cell = new CellSnapshot(new Position(x, y), x == 0, y == 0, x == size - 1, y == size - 1, false,
				        false, false, false, false, 0);
				cells.add(change.apply(cell));
			}
		}
		return new MazeSnapshot(1, size, size, cells);
	}

	/** Une pièce vide de {@code size} × {@code size} cases. */
	public static MazeSnapshot emptyRoom(int size) {
		return room(size, UnaryOperator.identity());
	}
}
