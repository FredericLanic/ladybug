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
package com.kycox.game.menu;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Les zones de l'écran où la souris agit, comme les boutons de la page web : chaque écran déclare les siennes en
 * se dessinant, l'interface (Swing, libGDX…) lui transmet le survol et le clic. Les coordonnées sont celles du
 * labyrinthe, en pixels : chaque interface convertit une fois les coordonnées de sa fenêtre.
 *
 * <p>Ne connaît ni souris ni écran : seulement des rectangles et ce qu'ils déclenchent.
 */
public final class ClickZones {
	/** Un rectangle de l'écran, en pixels du labyrinthe. */
	public record Bounds(int x, int y, int width, int height) {
		boolean contains(int pointX, int pointY) {
			return pointX >= x && pointX < x + width && pointY >= y && pointY < y + height;
		}
	}

	/** Ce que fait une zone qui n'a rien à faire à cet événement (le survol d'un bouton, par exemple). */
	public static final Runnable NO_ACTION = () -> {
	};

	private record Zone(Bounds bounds, Runnable onHover, Runnable onClick) {
	}

	private final List<Zone> zones = new ArrayList<>();

	/** Oublie toutes les zones : chaque écran redéclare les siennes à chaque dessin. */
	public void clear() {
		zones.clear();
	}

	/**
	 * Déclare une zone ; la dernière déclarée est au-dessus des autres.
	 *
	 * @param onHover ce que provoque la souris qui arrive sur la zone
	 * @param onClick ce que provoque un clic sur la zone
	 */
	public void add(Bounds bounds, Runnable onHover, Runnable onClick) {
		zones.add(new Zone(bounds, onHover, onClick));
	}

	/**
	 * La souris est en ce point.
	 *
	 * @return vrai s'il y a une zone : l'interface peut alors montrer une main
	 */
	public boolean hover(int x, int y) {
		return trigger(x, y, Zone::onHover);
	}

	/** @return vrai si un clic en ce point a touché une zone */
	public boolean click(int x, int y) {
		return trigger(x, y, Zone::onClick);
	}

	private boolean trigger(int x, int y, Function<Zone, Runnable> action) {
		var zone = topZoneAt(x, y);
		if (zone == null) {
			return false;
		}
		action.apply(zone).run();
		return true;
	}

	private Zone topZoneAt(int x, int y) {
		for (var index = zones.size() - 1; index >= 0; index--) {
			if (zones.get(index).bounds().contains(x, y)) {
				return zones.get(index);
			}
		}
		return null;
	}
}
