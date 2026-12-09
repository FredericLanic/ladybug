package com.kycox.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import com.kycox.game.engine.loop.SwingGameLoop;
import com.kycox.game.engine.view.MainFrame;

/**
 * Version du jeu (étape 2.2) : lue dans le manifest du jar, jamais écrite en dur.
 */
class MainLadybugTest {

	@Test
	void versionIsNeverHardCoded() {
		// En test, les classes ne viennent pas du jar : pas de manifest, donc la
		// version de développement. Dans le jar, c'est la version du pom.
		var expected = MainLadybug.class.getPackage().getImplementationVersion();

		assertThat(MainLadybug.gameVersion())
		        .isEqualTo(expected != null ? expected : MainLadybug.DEVELOPMENT_VERSION);
	}

	/** La fenêtre s'affiche d'abord, sur le fil Swing, puis la boucle du jeu démarre (4.1). */
	@Test
	void theWindowOpensThenTheLoopStarts() throws Exception {
		var frame = mock(MainFrame.class);
		var loop = mock(SwingGameLoop.class);

		new MainLadybug(frame, loop).run(null);
		SwingUtilities.invokeAndWait(() -> {
			// attend que le fil Swing ait traité le lancement
		});

		var order = inOrder(frame, loop);
		order.verify(frame).setVisible(true);
		order.verify(loop).start();
	}
}
