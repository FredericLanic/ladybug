package com.kycox.game.constant.fruits;

import com.kycox.game.properties.GameProperties;
import com.kycox.game.tools.FruitLighting;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.awt.*;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class Fruits {
	/** Absent dans les tests qui créent Fruits à la main : les images restent alors plates. */
	@Autowired(required = false)
	private GameProperties gameProperties;
	/** Images éclairées, calculées une seule fois par fruit. */
	private final Map<Integer, Image> litImages = new ConcurrentHashMap<>();

	private final int idBouchon = 0;
	private final Fruit cherry = new Fruit(1, FruitsImages.CHERRY, 5, 50);
	private final Fruit orange = new Fruit(3, FruitsImages.ORANGE, 15, 70);
	private final Fruit strawberry = new Fruit(4, FruitsImages.STRAWBERRY, 20, 77);
	private final Fruit apple = new Fruit(5, FruitsImages.APPLE, 25, 85);
	private final Fruit pear = new Fruit(6, FruitsImages.PEAR, 30, 92);
	private final Fruit banana = new Fruit(7, FruitsImages.BANANA, 35, 95);
	@Getter
	private Fruit currentFruit;
	private final Fruit fruitLimit = new Fruit(idBouchon, FruitsImages.CHERRY, 0, 110);

	public Fruits() {
		Fruit heart = new Fruit(2, FruitsImages.HEART, 10, 60);
		cherry.setNext(heart);
		heart.setNext(orange);
		orange.setNext(strawberry);
		strawberry.setNext(apple);
		apple.setNext(pear);
		pear.setNext(banana);
		banana.setNext(fruitLimit);

		init();
	}

	/** Vrai si les fruits sont en volume (sprites.volume) : ils se balancent alors à leur tige. */
	public boolean isSwaying() {
		return gameProperties != null && gameProperties.hasSpritesVolume();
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

	public Image getFruitImgById(int idRefFruit) {
		var fruit = getFruitById(cherry, idRefFruit);
		var flat = fruit.getFruitImage().getImage();
		if (gameProperties == null || !gameProperties.hasSpritesVolume()) {
			return flat;
		}
		return litImages.computeIfAbsent(fruit.getIdFruit(), id -> FruitLighting.apply(flat));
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
