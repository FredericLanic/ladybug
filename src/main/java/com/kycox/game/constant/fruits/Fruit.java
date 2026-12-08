package com.kycox.game.constant.fruits;

import lombok.Getter;
import lombok.Setter;

/**
 * Un fruit de la liste chaînée de {@link Fruits} : son numéro, ses points et le pourcentage
 * de gommes mangées à partir duquel il apparaît. Son image est dessinée par la vue
 * ({@code FruitImages}), pas ici : le cœur du jeu ne connaît pas AWT.
 */
@Getter
class Fruit {
	@Setter
	private int activationPercent;
	private final int idFruit;
	@Setter
	private Fruit next;
	private final int score;

	public Fruit(int idFruit, int score, int activationPercent) {
		this.idFruit = idFruit;
		this.score = score;
		this.activationPercent = activationPercent;
	}
}
