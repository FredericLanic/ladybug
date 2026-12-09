package com.kycox.game.properties;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Les réglages du jeu : « 1 » allume, « 0 » éteint ; les touches du clavier les
 * inversent. Propriété {@code sprites.volume} : 1 = personnages en volume, 0 = images plates.
 */
class GamePropertiesVolumeTest {

	private static GameProperties withVolume(String value) {
		return new GameProperties("1", "1", "blue", "1", value);
	}

	@Test
	@DisplayName("1 allume le volume")
	void oneTurnsVolumeOn() {
		assertThat(withVolume("1").hasSpritesVolume()).isTrue();
	}

	@Test
	@DisplayName("0 éteint le volume")
	void zeroTurnsVolumeOff() {
		assertThat(withVolume("0").hasSpritesVolume()).isFalse();
	}

	@Test
	@DisplayName("le constructeur garde chaque réglage à sa place")
	void theConstructorKeepsEachSetting() {
		var properties = new GameProperties("1", "0", "blue", "0", "1");

		assertThat(properties.hasGhostHat()).isTrue();
		assertThat(properties.hasGhostHeadBand()).isFalse();
		assertThat(properties.getLadybugColor()).isEqualTo("blue");
		assertThat(properties.hasLadybugSkin()).isFalse();
		assertThat(properties.hasSpritesVolume()).isTrue();
	}

	@Test
	@DisplayName("changer le chapeau, le bandeau ou la peau inverse le réglage, dans les deux sens")
	void changingASettingFlipsIt() {
		var properties = new GameProperties("1", "0", "blue", "1", "1");

		properties.changeGhostHat();
		properties.changeGhostHeadBand();
		properties.changeLadybugSkin();

		assertThat(properties.hasGhostHat()).isFalse();
		assertThat(properties.hasGhostHeadBand()).isTrue();
		assertThat(properties.hasLadybugSkin()).isFalse();

		properties.changeGhostHat();
		properties.changeGhostHeadBand();
		properties.changeLadybugSkin();

		assertThat(properties.hasGhostHat()).isTrue();
		assertThat(properties.hasGhostHeadBand()).isFalse();
		assertThat(properties.hasLadybugSkin()).isTrue();
	}

	@Test
	@DisplayName("init() écrit les réglages dans le journal sans erreur")
	void initLogsTheSettings() {
		new GameProperties("1", "0", "blue", "1", "1").init();
	}
}
