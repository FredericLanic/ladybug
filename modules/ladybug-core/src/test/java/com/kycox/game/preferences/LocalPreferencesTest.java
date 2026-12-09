package com.kycox.game.preferences;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.tools.GameMainConstants;

/**
 * Tests de {@link LocalPreferences}, les réglages propres à ce poste (étape 4.5).
 */
class LocalPreferencesTest {
	private final LocalPreferences preferences = new LocalPreferences();

	@Test
	@DisplayName("au démarrage : son actif, ni aide, ni debug, ni manette")
	void defaults() {
		assertThat(preferences.isSoundActive()).isTrue();
		assertThat(preferences.isShowHelpForKeys()).isFalse();
		assertThat(preferences.isShowHelpForXboxes()).isFalse();
		assertThat(preferences.isDebugMode()).isFalse();
		assertThat(preferences.isAtLeastOneXboxOneConnected()).isFalse();
	}

	@Test
	@DisplayName("couper le son renvoie le nouvel état, à annoncer à l'écran")
	void toggleSoundReturnsTheNewState() {
		assertThat(preferences.toggleSound()).isFalse();
		assertThat(preferences.isSoundActive()).isFalse();
		assertThat(preferences.toggleSound()).isTrue();
	}

	@Test
	@DisplayName("Entrée allume puis éteint le mode debug")
	void toggleDebugMode() {
		preferences.toggleDebugMode();
		assertThat(preferences.isDebugMode()).isTrue();
		preferences.toggleDebugMode();
		assertThat(preferences.isDebugMode()).isFalse();
	}

	@Test
	@DisplayName("la vue FPS est éteinte au départ, F8 la bascule")
	void fpsViewIsOffByDefaultAndToggles() {
		assertThat(preferences.isFpsView()).isFalse();

		preferences.toggleFpsView();
		assertThat(preferences.isFpsView()).isTrue();
		preferences.toggleFpsView();
		assertThat(preferences.isFpsView()).isFalse();
	}

	@Test
	@DisplayName("la caméra FPS regarde vers le haut au départ, puis suit Ladybug sauf à l'arrêt")
	void fpsHeadingFollowsLadybugExceptWhenStopped() {
		assertThat(preferences.getFpsHeading()).isEqualTo(GameMainConstants.POINT_UP);

		preferences.followFpsHeading(GameMainConstants.POINT_LEFT);
		assertThat(preferences.getFpsHeading()).isEqualTo(GameMainConstants.POINT_LEFT);

		preferences.followFpsHeading(GameMainConstants.POINT_ZERO);
		assertThat(preferences.getFpsHeading()).isEqualTo(GameMainConstants.POINT_LEFT);
	}
}
