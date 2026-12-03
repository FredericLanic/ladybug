package com.kycox.game.tools;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Ce qu'un personnage voit : la lumière, les fantômes, et une case autour de lui dans une zone cachée. */
class PerceptionTest {

	@Test
	@DisplayName("Les valeurs de toujours : lumière à 3,5 cases, fantômes à 4 cases, une case dans une zone cachée")
	void standardValues() {
		var standard = Perception.STANDARD;

		assertThat(standard.lightRadius()).isEqualTo(3.5);
		assertThat(standard.detectRadius()).isEqualTo(4.0);
		assertThat(standard.seesOpponentAlways()).isFalse();
		assertThat(standard.hiddenZoneRadius()).isEqualTo(Perception.DEFAULT_HIDDEN_ZONE_RADIUS);
	}

	@Test
	@DisplayName("Sans rayon donné, on voit une case autour de soi dans une zone cachée")
	void hiddenZoneRadiusDefaultsToOneCell() {
		var perception = new Perception(2.0, 3.0, false);

		assertThat(perception.hiddenZoneRadius()).isEqualTo(1.0);
		assertThat(Perception.DEFAULT_HIDDEN_ZONE_RADIUS).isEqualTo(1.0);
	}

	@Test
	@DisplayName("Le rayon dans une zone cachée peut être choisi")
	void hiddenZoneRadiusCanBeChosen() {
		var perception = new Perception(2.0, 3.0, true, 2.5);

		assertThat(perception.hiddenZoneRadius()).isEqualTo(2.5);
		assertThat(perception.seesOpponentAlways()).isTrue();
		assertThat(perception.lightRadius()).isEqualTo(2.0);
		assertThat(perception.detectRadius()).isEqualTo(3.0);
	}

	@Test
	@DisplayName("Deux perceptions aux mêmes valeurs sont égales, même si l'une prend le rayon par défaut")
	void equalityIgnoresHowTheDefaultWasGiven() {
		assertThat(new Perception(3.5, 4.0, false)).isEqualTo(Perception.STANDARD);
		assertThat(new Perception(3.5, 4.0, false, 1.0)).isEqualTo(Perception.STANDARD);
		assertThat(new Perception(3.5, 4.0, false, 2.0)).isNotEqualTo(Perception.STANDARD);
	}
}
