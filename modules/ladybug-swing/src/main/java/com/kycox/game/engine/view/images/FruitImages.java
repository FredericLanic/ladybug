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
package com.kycox.game.engine.view.images;

import java.awt.Image;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.properties.GameProperties;

/**
 * Les images des fruits, côté vue (étape 8.5b-2) : ce qu'un fruit dessine à l'écran, sans que
 * les règles de {@code Fruits} connaissent AWT.
 *
 * <p>Un fruit est repéré par son numéro, celui de la photo de la partie. Avec les sprites en
 * volume ({@code sprites.volume}), l'image est éclairée une seule fois puis gardée en mémoire.
 */
@GuiComponent
public class FruitImages {
	/** Absent dans les tests qui créent la classe à la main : les images restent alors plates. */
	private final GameProperties gameProperties;
	/** Images éclairées, calculées une seule fois par fruit. */
	private final Map<Integer, Image> litImages = new ConcurrentHashMap<>();

	public FruitImages(GameProperties gameProperties) {
		this.gameProperties = gameProperties;
	}

	/** Vrai si les fruits sont en volume (sprites.volume) : ils se balancent alors à leur tige. */
	public boolean isSwaying() {
		return gameProperties != null && gameProperties.hasSpritesVolume();
	}

	/** L'image à dessiner pour le fruit de ce numéro (la cerise si le numéro est inconnu). */
	public Image imageOf(int idFruit) {
		var flat = flatImageOf(idFruit).getImage();
		if (!isSwaying()) {
			return flat;
		}
		return litImages.computeIfAbsent(idFruit, id -> FruitLighting.apply(flat));
	}

	/** Les numéros sont ceux de {@code Fruits} : 1 cerise, 2 bretzel, 3 orange, 4 fraise, 5 pomme, 6 poire, 7 banane. */
	static FruitsImages flatImageOf(int idFruit) {
		return switch (idFruit) {
			case 2 -> FruitsImages.PRETZEL;
			case 3 -> FruitsImages.ORANGE;
			case 4 -> FruitsImages.STRAWBERRY;
			case 5 -> FruitsImages.APPLE;
			case 6 -> FruitsImages.PEAR;
			case 7 -> FruitsImages.BANANA;
			default -> FruitsImages.CHERRY;
		};
	}
}
