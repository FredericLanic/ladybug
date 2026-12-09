package com.kycox.game.constant.level.generator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Le constructeur pas à pas des réglages du générateur (pattern Builder, étape 7 bis.3). */
class GeneratorSettingsTest {

	@Test
	@DisplayName("un Builder sans réglage donne les réglages par défaut")
	void emptyBuilderGivesTheDefaults() {
		assertThat(GeneratorSettings.builder().build())
		        .isEqualTo(new GeneratorSettings(15, 4, 3, 0.15, 1, 4, 0, 0))
		        .isEqualTo(GeneratorSettings.defaults());
	}

	@Test
	@DisplayName("seules les valeurs nommées changent")
	void onlyNamedValuesChange() {
		var settings = GeneratorSettings.builder().width(19).secretDoors(2).build();

		assertThat(settings).isEqualTo(new GeneratorSettings(19, 4, 3, 0.15, 1, 4, 2, 0));
	}

	@Test
	@DisplayName("toBuilder recopie toutes les valeurs")
	void toBuilderCopiesEveryValue() {
		var original = new GeneratorSettings(21, 2, 5, 0.3, 2, 6, 1, 3);

		assertThat(original.toBuilder().build()).isEqualTo(original);
		assertThat(original.toBuilder().hiddenPockets(0).build())
		        .isEqualTo(new GeneratorSettings(21, 2, 5, 0.3, 2, 6, 1, 0));
	}

	@Test
	@DisplayName("build refuse une valeur impossible")
	void buildRejectsImpossibleValues() {
		var builder = GeneratorSettings.builder().width(16);

		assertThatThrownBy(builder::build).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("16");
		assertThatThrownBy(() -> GeneratorSettings.builder().loopDensity(1.5).build())
		        .isInstanceOf(IllegalArgumentException.class);
	}
}
