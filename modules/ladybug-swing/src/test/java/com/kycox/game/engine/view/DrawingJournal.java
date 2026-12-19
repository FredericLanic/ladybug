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
package com.kycox.game.engine.view;

import static org.mockito.Answers.RETURNS_DEFAULTS;
import static org.mockito.Mockito.mock;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Shape;
import java.util.Map;

import org.mockito.invocation.InvocationOnMock;

/**
 * Une ligne de journal par appel de dessin, pour les golden masters de la vue :
 * textes, images, couleurs, formes (leur cadre) et nombres ; les autres objets
 * ne sont pas décrits. Les nombres à virgule sont arrondis au dixième, pour
 * ignorer les écarts infimes d'une machine à l'autre.
 */
final class DrawingJournal {
	private DrawingJournal() {
	}

	/**
	 * Un dessin qui écrit chaque appel ; ses copies écrivent dans le même journal, sous le nom « copie ».
	 * Seuls les appels du fil qui dessine comptent : le ramasse-miettes appelle aussi {@code dispose()},
	 * depuis son propre fil et à un moment imprévisible ({@code Graphics.finalize()}).
	 */
	static Graphics2D recordingGraphics(StringBuilder journal, String origin) {
		var painter = Thread.currentThread();
		return mock(Graphics2D.class, call -> {
			if (Thread.currentThread() == painter) {
				describe(journal, origin, call, Map.of());
			}
			return "create".equals(call.getMethod().getName()) ? recordingGraphics(journal, "copie")
			        : RETURNS_DEFAULTS.answer(call);
		});
	}

	static void describe(StringBuilder journal, String origin, InvocationOnMock call, Map<Image, String> imageNames) {
		journal.append(origin).append(' ').append(call.getMethod().getName());
		for (var argument : call.getArguments()) {
			describeArgument(journal, argument, imageNames);
		}
		journal.append('\n');
	}

	private static void describeArgument(StringBuilder journal, Object argument, Map<Image, String> imageNames) {
		if (argument instanceof Double || argument instanceof Float) {
			journal.append(' ').append(rounded(((Number) argument).doubleValue()));
		} else if (argument instanceof Number number) {
			journal.append(' ').append(number);
		} else if (argument instanceof String text) {
			journal.append(" « ").append(text).append(" »");
		} else if (argument instanceof Image image) {
			journal.append(" [").append(imageNames.getOrDefault(image, "image")).append(']');
		} else if (argument instanceof Color color) {
			journal.append(" #").append(Integer.toHexString(color.getRGB()));
		} else if (argument instanceof Shape shape) {
			var bounds = shape.getBounds2D();
			journal.append(" forme ").append(rounded(bounds.getX())).append(' ').append(rounded(bounds.getY()))
			        .append(' ').append(rounded(bounds.getWidth())).append(' ').append(rounded(bounds.getHeight()));
		}
	}

	private static double rounded(double value) {
		return Math.round(value * 10) / 10.0;
	}
}
