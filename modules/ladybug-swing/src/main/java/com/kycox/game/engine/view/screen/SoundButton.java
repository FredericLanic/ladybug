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
import java.awt.Color;
import java.awt.Graphics2D;

import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.ClickZones.Bounds;
import com.kycox.game.preferences.LocalPreferences;

/**
 * Le haut-parleur en haut à gauche du menu, comme le bouton de la page web : un clic coupe ou remet le
 * son. Il est dessiné trait par trait, les images de haut-parleur des polices variant d'un poste à l'autre.
 */
final class SoundButton {
	static final Bounds BOUNDS = new Bounds(8, 8, 36, ControlBox.HEIGHT);
	private static final BasicStroke STROKE = new BasicStroke(2);
	/** Le contour du haut-parleur, à partir du coin haut gauche du bouton. */
	private static final int[] SPEAKER_X = { 7, 11, 17, 17, 11, 7 };
	private static final int[] SPEAKER_Y = { 11, 11, 6, 22, 17, 17 };

	private final ControlBox box;
	private final LocalPreferences preferences;
	private final Runnable toggleSound;
	private final ClickZones clickZones;

	SoundButton(CenteredText text, LocalPreferences preferences, Runnable toggleSound, ClickZones clickZones) {
		this.box = new ControlBox(text);
		this.preferences = preferences;
		this.toggleSound = toggleSound;
		this.clickZones = clickZones;
	}

	void draw(Graphics2D g2d) {
		// fond plein : la poursuite du menu peut passer à cet endroit dans une petite fenêtre
		g2d.setColor(Color.black);
		g2d.fillRect(BOUNDS.x(), BOUNDS.y(), BOUNDS.width(), BOUNDS.height());
		box.draw(g2d, BOUNDS, "", ControlBox.State.NORMAL);
		SmoothEdges.draw(g2d, () -> drawSpeaker(g2d));
		clickZones.add(BOUNDS, ClickZones.NO_ACTION, toggleSound);
	}

	private void drawSpeaker(Graphics2D g2d) {
		g2d.setStroke(STROKE);
		g2d.setColor(Color.white);
		g2d.fillPolygon(shifted(SPEAKER_X, BOUNDS.x()), shifted(SPEAKER_Y, BOUNDS.y()), SPEAKER_X.length);
		if (preferences.isSoundActive()) {
			drawWaves(g2d);
		} else {
			drawCross(g2d);
		}
	}

	private static void drawWaves(Graphics2D g2d) {
		g2d.drawArc(BOUNDS.x() + 16, BOUNDS.y() + 10, 8, 8, -60, 120);
		g2d.drawArc(BOUNDS.x() + 14, BOUNDS.y() + 6, 16, 16, -60, 120);
	}

	private static void drawCross(Graphics2D g2d) {
		var left = BOUNDS.x() + 21;
		var top = BOUNDS.y() + 10;
		g2d.setColor(Color.red);
		g2d.drawLine(left, top, left + 8, top + 8);
		g2d.drawLine(left, top + 8, left + 8, top);
	}

	private static int[] shifted(int[] points, int offset) {
		var moved = points.clone();
		for (var i = 0; i < moved.length; i++) {
			moved[i] += offset;
		}
		return moved;
	}
}
