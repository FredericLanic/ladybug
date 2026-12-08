package com.kycox.game.constant.fruits;

import lombok.Getter;
import org.springframework.stereotype.Component;

/**
 * Les fruits du jeu et leurs règles : dans quel ordre ils apparaissent, combien ils rapportent
 * et à partir de quel pourcentage de gommes mangées. Les images sont dans
 * {@code engine.view.images.FruitImages} (étape 8.5b-2).
 */
@Component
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
		Fruit heart = new Fruit(2, 10, 60);
		cherry.setNext(heart);
		heart.setNext(orange);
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
