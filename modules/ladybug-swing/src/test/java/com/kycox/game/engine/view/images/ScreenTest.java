package com.kycox.game.engine.view.images;

import static org.assertj.core.api.Assertions.assertThat;

import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Rectangle;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Dimensions de la fenêtre (étape 2.8, dette D18) : le labyrinthe et la zone du
 * bas tiennent dans la place disponible, et le bloc est centré.
 */
class ScreenTest {

	private static double totalHeight(Screen screen) {
		return screen.getTopHeight() + screen.getEdgeGameSide() + screen.getBottomZoneHeight()
		        + screen.getBottomGapHeight();
	}

	@Test
	void macBookUsableAreaFitsTheWholeMazeAndIsCentered() {
		// écran du Mac de Frédéric : 956 px de haut, 33 px de barre de menus
		var screen = new Screen(new Rectangle(0, 33, 1470, 923));

		assertThat(screen.getEdgeGameSide()).isEqualTo(720);
		assertThat(screen.getBottomZoneHeight()).isEqualTo(101);
		assertThat(screen.getTopHeight()).isEqualTo(51);
		assertThat(screen.getBottomGapHeight()).isEqualTo(51);
		assertThat(totalHeight(screen)).isEqualTo(923);
	}

	@Test
	void bottomZoneGrowsWithTheScreenUpToThreeBlocks() {
		// HP 27w : 1 080 px
		var screen = new Screen(new Rectangle(0, 0, 1920, 1080));

		assertThat(screen.getBottomZoneHeight()).isEqualTo(144);
		assertThat(screen.getTopHeight()).isEqualTo(108);
		assertThat(screen.getBottomGapHeight()).isEqualTo(108);
	}

	@Test
	void bottomZoneNeverGoesBelowTwoBlocks() {
		var screen = new Screen(new Rectangle(0, 0, 1366, 768));

		assertThat(screen.getBottomZoneHeight()).isEqualTo(96);
		assertThat(screen.getTopHeight()).isZero();
		assertThat(screen.getBottomGapHeight()).isZero();
	}

	@Test
	void gameZoneIsWideEnoughForTheWidestMazeAndCenteredOnTheScreen() {
		var screen = new Screen(new Rectangle(0, 0, 1920, 1080));

		assertThat(screen.getGameZoneWidth()).isEqualTo(21 * 48);
		assertThat(screen.getBorderWidth()).isEqualTo((1920 - 21 * 48) / 2.0);
	}

	@Test
	void narrowScreenHasNoNegativeBorder() {
		var screen = new Screen(new Rectangle(0, 0, 900, 1080));

		assertThat(screen.getBorderWidth()).isZero();
	}

	@Test
	void windowGoesOnTheGivenScreen() {
		// second écran au-dessus du premier (comme le HP 27w)
		var secondScreen = new Rectangle(-242, -1080, 1920, 1080);

		assertThat(new Screen(secondScreen).getUsableBounds()).isEqualTo(secondScreen);
	}

	@Test
	@DisplayName("La place disponible retire les marges de l'écran (barre de menus, Dock, barre des tâches)")
	void usableAreaRemovesTheScreenInsets() {
		var bounds = new Rectangle(-242, -1080, 1920, 1080);
		var insets = new Insets(25, 10, 48, 5);

		assertThat(Screen.insideInsets(bounds, insets)).isEqualTo(new Rectangle(-232, -1055, 1905, 1007));
	}

	@Test
	@DisplayName("Sur un vrai écran, la zone de jeu est celle de l'écran de la souris (pas en intégration continue)")
	void realScreenGivesAUsableArea() {
		assumeFalse(GraphicsEnvironment.isHeadless(), "pas d'écran : machine sans affichage");
		var screen = new Screen();

		assertThat(screen.getScreenWidth()).isPositive();
		assertThat(screen.getScreenHeight()).isPositive();
	}
}