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
package com.kycox.game.constant.fruits;

import lombok.Getter;

/**
 * Les fruits du jeu et leurs règles : dans quel ordre ils apparaissent, combien ils rapportent
 * et à partir de quel pourcentage de gommes mangées. Les images sont dans
 * {@code engine.view.images.FruitImages} (étape 8.5b-2).
 */
public class Fruits {
	private final int idBouchon = 0;
	private final Fruit cherry = new Fruit(1, 5, 50);
	private final Fruit orange = new Fruit(3, 15, 70);
	private final Fruit strawberry = new Fruit(4, 20, 77);
	private final Fruit apple = new Fruit(5, 25, 85);
	private final Fruit pear = new Fruit(6, 30, 92);
	private final Fruit banana = new Fruit(7, 35, 95);
	@Getter
	private Fruit currentFruit;
	private final Fruit fruitLimit = new Fruit(idBouchon, 0, 110);

	public Fruits() {
		Fruit pretzel = new Fruit(2, 10, 60);
		cherry.setNext(pretzel);
		pretzel.setNext(orange);
		orange.setNext(strawberry);
		strawberry.setNext(apple);
		apple.setNext(pear);
		pear.setNext(banana);
		banana.setNext(fruitLimit);

		init();
	}

	public int getActivationPercent() {
		return currentFruit.getActivationPercent();
	}

	public int getCurrentIdFruit() {
		return currentFruit.getIdFruit();
	}

	private Fruit getFruitById(Fruit fruit, int idRefFruit) {
		if (fruit.getIdFruit() != idRefFruit && fruit.getIdFruit() != idBouchon) {
			return getFruitById(fruit.getNext(), idRefFruit);
		}
		return fruit;
	}

	public int getScoreFruitById(int idRefFruit) {
		return getFruitById(cherry, idRefFruit).getScore();
	}

	public void init() {
		currentFruit = cherry;
	}

	public void next() {
		currentFruit = currentFruit.getNext();
	}

}
