package com.kycox.game.engine.view.left;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.engine.model.EventGameModel;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.testutil.Snapshots;

/**
 * Le panneau de gauche : il reste noir, et n'affiche les informations de Ladybug et
 * des fantômes que si le mode debug est allumé (7F-0 : la bande est plus étroite, le
 * texte est raccourci pour y tenir).
 */
class PageLeftViewTest {
	private static final int WIDTH = 231;
	private static final int HEIGHT = 600;

	private static BufferedImage paint(boolean debug, boolean withSnapshot) {
		var preferences = new LocalPreferences();
		if (debug) {
			preferences.toggleDebugMode();
		}
		var view = new PageLeftView(preferences);
		view.setSize(WIDTH, HEIGHT);
		if (withSnapshot) {
			var snapshot = Snapshots.inGame(Snapshots.ladybug(false, false),
			        List.of(Snapshots.humanGhost(false, false)));
			view.onApplicationEvent(new EventGameModel(new Object(), snapshot));
		}
		var image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
		var graphics = image.createGraphics();
		view.paintComponent(graphics);
		graphics.dispose();
		return image;
	}

	private static long nonBlackPixels(BufferedImage image) {
		var count = 0L;
		for (var y = 0; y < image.getHeight(); y++) {
			for (var x = 0; x < image.getWidth(); x++) {
				if ((image.getRGB(x, y) & 0xFFFFFF) != 0) {
					count++;
				}
			}
		}
		return count;
	}

	@Test
	@DisplayName("avec le mode debug, les informations de Ladybug et du fantôme sont écrites")
	void debugModeWritesTheInformation() {
		assertThat(nonBlackPixels(paint(true, true))).isPositive();
	}

	@Test
	@DisplayName("sans le mode debug, le panneau reste entièrement noir")
	void noDebugMeansBlack() {
		assertThat(nonBlackPixels(paint(false, true))).isZero();
	}

	@Test
	@DisplayName("avant le premier battement, le panneau est noir même en mode debug")
	void blackBeforeTheFirstBeat() {
		assertThat(nonBlackPixels(paint(true, false))).isZero();
	}
}
