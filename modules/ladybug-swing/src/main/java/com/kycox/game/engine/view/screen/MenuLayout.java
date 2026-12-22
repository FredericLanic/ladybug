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

import java.awt.Font;
import java.awt.FontMetrics;

/**
 * Où le menu pose ses éléments, comme la page web : un haut fixe d'après la hauteur de la fenêtre, le titre sous la
 * poursuite, puis les boutons l'un sous l'autre. Les mesures sont celles de la feuille de style de la page.
 */
final class MenuLayout {
	/** Le menu ne monte jamais plus haut que cela : il laisse la place à la poursuite. */
	private static final int MIN_TOP = 78;
	/** Le menu est posé pour que le plus grand écran, poursuite comprise, soit centré : voir la page web. */
	private static final int HALF_HEIGHT = 310;
	/** La poursuite est posée juste au-dessus du titre. */
	private static final int CHASE_ABOVE_MENU = 78;
	private static final int TITLE_BASELINE_BELOW_TOP = 53;
	private static final int FIRST_BOX_BELOW_TOP = 89;
	/** La largeur d'un bouton : celle de la colonne du menu de la page web. */
	static final int BOX_WIDTH = 300;
	/** La hauteur d'un bouton : un texte de 16 pixels, 8 pixels de marge, un cadre de 2 pixels. */
	static final int BOX_HEIGHT = 38;
	/** D'un bouton au suivant : sa hauteur et 8 pixels de marge de chaque côté, qui se rejoignent. */
	private static final int BOX_PITCH = 46;
	/** L'espace ajouté avant et après la partie qui s'ouvre sous une entrée du menu. */
	static final int SECTION_GAP = 12;

	/** La police des textes du menu et des salles : celle de la page web, simple, de 16 pixels. */
	static final Font TEXT_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 16);
	/** La police des boutons, listes et champs des cadres : 14 pixels. */
	static final Font CONTROL_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 14);

	private MenuLayout() {
	}

	/** Le haut du menu : fixe, pour que les zones qui s'ouvrent dessous ne le déplacent pas. */
	static int top(ScreenFrame frame) {
		return Math.max(MIN_TOP, frame.height() / 2 - HALF_HEIGHT);
	}

	/** Le bord haut de la bande de la poursuite. */
	static int chaseTop(ScreenFrame frame) {
		return top(frame) - CHASE_ABOVE_MENU;
	}

	/** La ligne de base du titre. */
	static int titleBaseline(ScreenFrame frame) {
		return top(frame) + TITLE_BASELINE_BELOW_TOP;
	}

	/** Le bord haut du premier bouton ; les autres suivent. */
	static int firstBoxTop(ScreenFrame frame) {
		return top(frame) + FIRST_BOX_BELOW_TOP;
	}

	/** Le bord haut du bouton de ce rang, en commençant à 0. */
	static int boxTop(ScreenFrame frame, int index) {
		return boxTopFrom(firstBoxTop(frame), index);
	}

	/** Le bord haut du bouton de ce rang, en commençant à 0, quand le premier a son bord haut ici. */
	static int boxTopFrom(int firstTop, int index) {
		return firstTop + index * BOX_PITCH;
	}

	/** La ligne de base d'un texte centré en hauteur dans un bouton dont voici le bord haut. */
	static int baselineIn(FontMetrics metrics, int boxTop) {
		return baselineIn(metrics, boxTop, BOX_HEIGHT);
	}

	/** La ligne de base d'un texte centré en hauteur dans une zone de cette hauteur. */
	static int baselineIn(FontMetrics metrics, int top, int height) {
		return top + (height + metrics.getAscent() - metrics.getDescent()) / 2;
	}
}
