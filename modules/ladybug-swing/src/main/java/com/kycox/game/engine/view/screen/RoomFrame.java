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

import java.awt.BasicStroke;
import java.awt.Graphics2D;

import com.kycox.game.menu.ClickZones.Bounds;

/**
 * Un cadre bleu de la salle, comme les cadres de la colonne de la page web : 300 pixels de large, des lignes de
 * 28 pixels séparées de 12 pixels (8 dans un cadre serré), 12 pixels de marge en haut et en bas, 10 de chaque côté.
 */
final class RoomFrame {
	/** La hauteur d'une ligne. */
	static final int ROW_HEIGHT = ControlBox.HEIGHT;
	private static final int PADDING_X = 10;
	private static final int PADDING_Y = 12;
	private static final int ROW_GAP = 12;
	private static final int TIGHT_ROW_GAP = 8;
	/** L'espace entre deux cadres. */
	static final int FRAME_GAP = 8;
	private static final BasicStroke STROKE = new BasicStroke(2);
	private static final int ARC = 16;

	private final Bounds bounds;
	private final int rowGap;

	/**
	 * @param top  le bord haut du cadre
	 * @param rows le nombre de lignes qu'il contient
	 */
	RoomFrame(ScreenFrame frame, int top, int rows) {
		this(frame, top, rows, ROW_GAP);
	}

	/** Un cadre aux lignes rapprochées, pour que la salle du poste laisse voir le reste du menu. */
	static RoomFrame tight(ScreenFrame frame, int top, int rows) {
		return new RoomFrame(frame, top, rows, TIGHT_ROW_GAP);
	}

	private RoomFrame(ScreenFrame frame, int top, int rows, int rowGap) {
		this.rowGap = rowGap;
		this.bounds = new Bounds((frame.width() - MenuLayout.BOX_WIDTH) / 2, top, MenuLayout.BOX_WIDTH,
		        2 * PADDING_Y + rows * ROW_HEIGHT + (rows - 1) * rowGap);
	}

	/** Le bord bas du cadre, plus l'espace qui le sépare du suivant. */
	int nextTop() {
		return bounds.y() + bounds.height() + FRAME_GAP;
	}

	/** Où est la ligne de ce rang, en commençant à 0 : tout entre les marges du cadre. */
	Bounds row(int index) {
		return new Bounds(bounds.x() + PADDING_X, bounds.y() + PADDING_Y + index * (ROW_HEIGHT + rowGap),
		        bounds.width() - 2 * PADDING_X, ROW_HEIGHT);
	}

	void draw(Graphics2D g2d) {
		SmoothEdges.draw(g2d, () -> {
			g2d.setStroke(STROKE);
			g2d.setColor(EntryBox.FRAME);
			g2d.drawRoundRect(bounds.x(), bounds.y(), bounds.width(), bounds.height(), ARC, ARC);
		});
	}
}
