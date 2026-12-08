package com.kycox.game.engine.view;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.engine.controller.KeyboardController;
import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.model.EventGameModel;
import com.kycox.game.engine.view.ghost.GhostView;
import com.kycox.game.engine.view.ladybug.LadybugDyingView;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.engine.view.map.LampVeil;
import com.kycox.game.engine.view.map.MazeTheme;
import com.kycox.game.engine.view.map.ScreenBlockView;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.testutil.Mazes;
import com.kycox.game.testutil.Snapshots;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * La bascule vers la vue à la première personne (prototype FPS) : en pleine partie et
 * touche F8 activée, {@link CentralView} dessine les murs vus des yeux de Ladybug au lieu
 * de la vue du dessus, et la caméra suit la direction de Ladybug.
 */
class CentralViewFirstPersonTest {
	private static final int SIZE = 200;
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;

	private ScreenBlockView screenBlockView;
	private LocalPreferences preferences;
	private CentralView view;

	@BeforeEach
	void createView() {
		screenBlockView = mock(ScreenBlockView.class);
		preferences = new LocalPreferences();
		view = new CentralView(mock(GhostView.class), mock(KeyboardController.class), mock(LadybugDyingView.class),
		        mock(LadybugView.class), screenBlockView,
		        mock(LadybugMessagesBundle.class, call -> call.getMethod().getReturnType() == String.class ? "x" : null),
		        preferences, MazeTheme.defaults(), mock(LampVeil.class));
		view.setSize(SIZE, SIZE);
	}

	/** Ladybug au centre d'une pièce de 5 × 5 cases, qui regarde dans la direction donnée. */
	private BufferedImage paint(Position viewDirection) {
		var ladybug = new LadybugSnapshot("Ladybug", new Position(2 * BLOCK, 2 * BLOCK), new Position(2, 2),
		        viewDirection, LadybugStatus.NORMAL, 3, false, 0, false, false, 0);
		var base = Snapshots.inGame(ladybug, List.of());
		var snapshot = new GameSnapshot(base.status(), base.numLevel(), base.score(), base.nbrPlayers(), ladybug,
		        base.ghosts(), Mazes.emptyRoom(5), false, LevelRendering.LINES_RENDERING, base.scoreMessages(),
		        base.sounds(), base.lobby());
		view.onApplicationEvent(new EventGameModel(new Object(), snapshot));
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
		var graphics = image.createGraphics();
		view.paintComponent(graphics);
		graphics.dispose();
		return image;
	}

	@Test
	@DisplayName("vue FPS éteinte : la vue du dessus est dessinée")
	void fpsOffDrawsTheTopView() {
		paint(GameMainConstants.POINT_RIGHT);

		verify(screenBlockView).displayWholeMaze(any(), any(), any());
	}

	@Test
	@DisplayName("vue FPS allumée : le mur est dessiné au centre et la vue du dessus ne l'est pas")
	void fpsOnDrawsTheWallInsteadOfTheTopView() {
		preferences.toggleFpsView();

		var image = paint(GameMainConstants.POINT_RIGHT);

		verify(screenBlockView, never()).displayWholeMaze(any(), any(), any());
		var center = new Color(image.getRGB(SIZE / 2, SIZE / 2));
		assertThat(center.getBlue()).isGreaterThan(center.getRed());
	}

	@Test
	@DisplayName("la caméra prend la direction de Ladybug")
	void cameraFollowsLadybugDirection() {
		preferences.toggleFpsView();

		paint(GameMainConstants.POINT_LEFT);

		assertThat(preferences.getFpsHeading()).isEqualTo(GameMainConstants.POINT_LEFT);
	}
}
