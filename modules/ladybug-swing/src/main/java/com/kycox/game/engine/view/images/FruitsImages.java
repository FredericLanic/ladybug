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
import java.util.Objects;

import javax.swing.ImageIcon;

import lombok.Getter;

@Getter
public enum FruitsImages {
	APPLE("apple.png"), BANANA("banana.png"), CHERRY("cherry.png"), PRETZEL("pretzel.png"), ORANGE("orange.png"),
	PEAR("pear.png"), STRAWBERRY("strawberry.png");

	private final Image image;
	private final ClassLoader classLoader = getClass().getClassLoader();

	FruitsImages(String fileName) {
		var pathName = "images/fruits/" + fileName;
		image = new ImageIcon(Objects.requireNonNull(classLoader.getResource(pathName))).getImage();
	}
}
